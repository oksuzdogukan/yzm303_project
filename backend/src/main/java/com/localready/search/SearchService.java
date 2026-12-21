package com.localready.search;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.localready.assessment.Assessment;
import com.localready.assessment.AssessmentService;
import com.localready.assessment.AssessmentStatus;
import com.localready.assessment.DocumentSnapshot;
import com.localready.assessment.EvaluationRunner;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.DocumentFact;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.ResultStatus;
import com.localready.search.Comparison.Cell;
import com.localready.search.Comparison.Column;
import com.localready.search.Comparison.Row;
import com.localready.search.Comparison.Source;
import com.localready.search.filter.SupplierFilter;
import com.localready.search.port.SupplierDirectory;
import com.localready.search.port.SupplierDirectory.SupplierProfile;

/** Buyer-side supplier search and side-by-side comparison (FR-12). Reads only, changes nothing. */
@Service
public class SearchService {

    static final int MIN_COMPARE = 2;
    static final int MAX_COMPARE = 5;

    private final SupplierDirectory directory;
    private final SupplierFactsProvider supplierFacts;
    private final AssessmentService assessments;
    private final CriteriaVersionProvider criteria;
    private final EvaluationRunner evaluationRunner;
    private final Clock clock;

    public SearchService(SupplierDirectory directory, SupplierFactsProvider supplierFacts,
                         AssessmentService assessments, CriteriaVersionProvider criteria,
                         EvaluationRunner evaluationRunner, Clock clock) {
        this.directory = directory;
        this.supplierFacts = supplierFacts;
        this.assessments = assessments;
        this.criteria = criteria;
        this.evaluationRunner = evaluationRunner;
        this.clock = clock;
    }

    /**
     * Suppliers matching every filter, sorted by name.
     *
     * @param buyerOrganizationId the searching company; statuses are shown relative to it.
     *                            {@code null} (admin): no status is known
     */
    public List<SupplierMatch> search(SearchQuery query, Long buyerOrganizationId) {
        LocalDate today = LocalDate.now(clock);
        List<SupplierFilter> filters = query.toFilters(today);
        Map<Long, AssessmentStatus> statuses = latestStatusBySupplier(buyerOrganizationId);

        return directory.allSuppliers().stream()
                .map(profile -> new SupplierCandidate(profile,
                        Optional.ofNullable(statuses.get(profile.id())),
                        () -> documentsOf(profile.id())))
                .filter(candidate -> filters.stream().allMatch(f -> f.matches(candidate)))
                .map(SupplierMatch::of)
                .sorted(Comparator.comparing(SupplierMatch::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /**
     * Compares 2 to 5 suppliers against one criteria version. A supplier with an evaluated
     * assessment for that version shows its stored results; others get a live preview.
     */
    public Comparison compare(long criteriaVersionId, List<Long> supplierIds) {
        List<Long> ids = List.copyOf(new LinkedHashSet<>(supplierIds));   // drop duplicates, keep order
        if (ids.size() < MIN_COMPARE || ids.size() > MAX_COMPARE) {
            throw new IllegalArgumentException("Compare " + MIN_COMPARE + " to " + MAX_COMPARE + " different suppliers");
        }
        List<RequirementSpec> requirements = criteria.requirementsOf(criteriaVersionId);

        List<Column> columns = new ArrayList<>();
        List<Map<Long, CriterionResult>> resultsPerSupplier = new ArrayList<>();
        for (long supplierId : ids) {
            SupplierProfile profile = directory.find(supplierId)
                    .orElseThrow(() -> new IllegalArgumentException("No supplier " + supplierId));
            Optional<Assessment> assessment = assessments.latestFor(supplierId, criteriaVersionId)
                    .filter(a -> a.evaluatedAt().isPresent());
            List<CriterionResult> results = assessment
                    .map(Assessment::effectiveResults)
                    .orElseGet(() -> evaluationRunner.evaluate(supplierId, criteriaVersionId).results());

            columns.add(new Column(supplierId, profile.name(),
                    assessment.isPresent() ? Source.ASSESSMENT : Source.PREVIEW,
                    assessment.map(Assessment::id).orElse(null),
                    assessment.map(Assessment::status).orElse(null),
                    score(results), allMandatoryMet(results)));
            resultsPerSupplier.add(byRequirementId(results));
        }

        List<Row> rows = requirements.stream()
                .map(req -> new Row(req.id(), req.name(), req.mandatory(), req.weight(),
                        resultsPerSupplier.stream().map(results -> cell(results.get(req.id()))).toList()))
                .toList();
        var version = criteria.labelOf(criteriaVersionId);
        return new Comparison(criteriaVersionId, version.setName(), version.versionNumber(), columns, rows);
    }

    /** Weighted share of MET criteria, 0-100. Optional criteria count too, so they lower the score when missing. */
    static int score(List<CriterionResult> results) {
        int total = results.stream().mapToInt(CriterionResult::weight).sum();
        if (total == 0) {
            return 0;
        }
        int met = results.stream().filter(r -> r.status() == ResultStatus.MET).mapToInt(CriterionResult::weight).sum();
        return Math.round(100f * met / total);
    }

    static boolean allMandatoryMet(List<CriterionResult> results) {
        return results.stream().filter(CriterionResult::mandatory).allMatch(r -> r.status() == ResultStatus.MET);
    }

    private static Map<Long, CriterionResult> byRequirementId(List<CriterionResult> results) {
        Map<Long, CriterionResult> map = new HashMap<>();
        results.forEach(r -> map.put(r.requirementId(), r));
        return map;
    }

    /** A criterion without a result cannot happen for the same version, but never break the table. */
    private static Cell cell(CriterionResult result) {
        return result == null
                ? new Cell(ResultStatus.MISSING, "No result for this criterion")
                : new Cell(result.status(), result.result().reason());
    }

    private Map<Long, AssessmentStatus> latestStatusBySupplier(Long buyerOrganizationId) {
        if (buyerOrganizationId == null) {
            return Map.of();
        }
        Map<Long, AssessmentStatus> latest = new HashMap<>();
        // ofBuyer is newest first, so the first status seen per supplier is the latest one
        for (Assessment a : assessments.ofBuyer(buyerOrganizationId)) {
            latest.putIfAbsent(a.supplierId(), a.status());
        }
        return latest;
    }

    private List<DocumentFact> documentsOf(long supplierId) {
        return supplierFacts.factsOf(supplierId).documents().stream().map(DocumentSnapshot::toFact).toList();
    }

    /** One search hit. */
    public record SupplierMatch(long supplierId, String name, String sector, String city,
                                AssessmentStatus statusForBuyer) {

        static SupplierMatch of(SupplierCandidate c) {
            SupplierProfile p = c.profile();
            return new SupplierMatch(p.id(), Objects.requireNonNullElse(p.name(), ""), p.sector(), p.city(),
                    c.statusForBuyer().orElse(null));
        }
    }
}
