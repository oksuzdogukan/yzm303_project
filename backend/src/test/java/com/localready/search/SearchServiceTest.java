package com.localready.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.localready.assessment.Assessment;
import com.localready.assessment.AssessmentService;
import com.localready.assessment.AssessmentStatus;
import com.localready.assessment.DocumentSnapshot;
import com.localready.assessment.EvaluationRunner;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.assessment.port.CriteriaVersionProvider.VersionLabel;
import com.localready.assessment.port.RequirementChecker;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.assessment.port.SupplierFactsProvider.SupplierFacts;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.RuleParams;
import com.localready.evaluation.RuleType;
import com.localready.evaluation.TestRequirement;
import com.localready.search.Comparison.Source;
import com.localready.search.SearchService.SupplierMatch;
import com.localready.search.port.SupplierDirectory;
import com.localready.search.port.SupplierDirectory.SupplierProfile;

class SearchServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    private static final long BUYER = 30L;
    private static final long VERSION = 20L;

    private final SupplierProfile yildiz = new SupplierProfile(1L, "Yıldız Kaynak", "Kaynak", "Kocaeli");
    private final SupplierProfile demir = new SupplierProfile(2L, "Demir Atölye", "Kaynak", "İstanbul");
    private final SupplierProfile cam = new SupplierProfile(3L, "Cam Boya", "Boya", "Kocaeli");

    private final Map<Long, List<DocumentSnapshot>> documents = Map.of(
            1L, List.of(doc("ISO_9001", LocalDate.of(2027, 8, 14))),
            2L, List.of(doc("ISO_9001", LocalDate.of(2026, 1, 1))),     // expired
            3L, List.of());
    private final List<Long> documentCalls = new ArrayList<>();

    // ISO 9001 (mandatory, weight 3), ISO 14001 (optional, weight 1)
    private final RequirementSpec iso9001 = new TestRequirement(100L, "ISO 9001", RuleType.DOCUMENT_VALID, RuleParams.empty(), true, 3);
    private final RequirementSpec iso14001 = new TestRequirement(101L, "ISO 14001", RuleType.DOCUMENT_VALID, RuleParams.empty(), false, 1);

    private final AssessmentService assessments = mock(AssessmentService.class);
    private SearchService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        SupplierDirectory directory = new SupplierDirectory() {
            @Override
            public List<SupplierProfile> allSuppliers() {
                return List.of(yildiz, demir, cam);
            }

            @Override
            public Optional<SupplierProfile> find(long id) {
                return allSuppliers().stream().filter(p -> p.id() == id).findFirst();
            }
        };
        SupplierFactsProvider facts = supplierId -> {
            documentCalls.add(supplierId);
            return new SupplierFacts(documents.get(supplierId), null);
        };
        CriteriaVersionProvider criteria = new CriteriaVersionProvider() {
            @Override
            public List<RequirementSpec> requirementsOf(long criteriaVersionId) {
                return List.of(iso9001, iso14001);
            }

            @Override
            public boolean isAvailableForNewApplication(long criteriaVersionId) {
                return true;
            }

            @Override
            public long ownerOrganizationOf(long criteriaVersionId) {
                return BUYER;
            }

            @Override
            public VersionLabel labelOf(long criteriaVersionId) {
                return new VersionLabel("Welding subcontractor qualification", 1);
            }
        };
        // fake rule engine: MET if a valid document of the criterion's name exists
        RequirementChecker checker = (requirement, ctx) -> {
            String type = requirement.name().replace(' ', '_');
            return ctx.findValidDocument(List.of(type), 0).isPresent()
                    ? RequirementResult.met(type + " geçerli")
                    : RequirementResult.missing(type + " yok", type + " yükleyin");
        };
        service = new SearchService(directory, facts, assessments, criteria,
                new EvaluationRunner(criteria, facts, checker, clock), clock);
    }

    @Test
    void emptyQueryReturnsAllSortedByNameWithoutLoadingDocuments() {
        List<SupplierMatch> all = service.search(new SearchQuery(null, null, null, null, null), BUYER);

        assertThat(all).extracting(SupplierMatch::name).containsExactly("Cam Boya", "Demir Atölye", "Yıldız Kaynak");
        assertThat(documentCalls).isEmpty();
    }

    @Test
    void filtersAreCombinedWithAnd() {
        List<SupplierMatch> found = service.search(
                new SearchQuery(null, "kaynak", null, List.of("ISO_9001"), null), BUYER);

        assertThat(found).extracting(SupplierMatch::supplierId).containsExactly(1L);   // Demir's ISO 9001 expired
        assertThat(documentCalls).containsExactlyInAnyOrder(1L, 2L);                    // Cam dropped by sector first
    }

    @Test
    void statusIsTheLatestAssessmentAtThisBuyer() {
        Assessment older = assessment(1L, 1L, AssessmentStatus.NOT_QUALIFIED);
        Assessment newer = assessment(2L, 1L, AssessmentStatus.QUALIFIED);
        when(assessments.ofBuyer(BUYER)).thenReturn(List.of(newer, older));   // newest first

        List<SupplierMatch> found = service.search(
                new SearchQuery(null, null, null, null, Set.of(AssessmentStatus.QUALIFIED)), BUYER);

        assertThat(found).singleElement().satisfies(m -> {
            assertThat(m.supplierId()).isEqualTo(1L);
            assertThat(m.statusForBuyer()).isEqualTo(AssessmentStatus.QUALIFIED);
        });
    }

    @Test
    void compareUsesStoredAssessmentOrLivePreview() {
        // Demir has a decided assessment where a reviewer accepted ISO 9001 despite the expired file
        Assessment demirAssessment = assessment(7L, 2L, AssessmentStatus.IN_REVIEW);
        demirAssessment.recordEvaluation(List.of(
                CriterionResult.automatic(iso9001, RequirementResult.notMet("Süresi dolmuş", null)),
                CriterionResult.automatic(iso14001, RequirementResult.missing("Yok", null))), List.of(), NOW);
        demirAssessment.overrideResult(100L, RequirementResult.met("Yenisi gösterildi"), 9L, NOW);
        when(assessments.latestFor(2L, VERSION)).thenReturn(Optional.of(demirAssessment));
        when(assessments.latestFor(1L, VERSION)).thenReturn(Optional.empty());

        Comparison table = service.compare(VERSION, List.of(1L, 2L));

        assertThat(table.suppliers()).extracting(Comparison.Column::source)
                .containsExactly(Source.PREVIEW, Source.ASSESSMENT);
        assertThat(table.suppliers().get(1).assessmentId()).isEqualTo(7L);
        assertThat(table.suppliers()).extracting(Comparison.Column::score).containsExactly(75, 75);   // 3 of 4 weight
        assertThat(table.suppliers()).allMatch(Comparison.Column::allMandatoryMet);

        assertThat(table.rows()).extracting(Comparison.Row::name).containsExactly("ISO 9001", "ISO 14001");
        assertThat(table.rows().get(0).cells()).extracting(Comparison.Cell::reason)
                .containsExactly("ISO_9001 geçerli", "Yenisi gösterildi");
        assertThat(table.rows().get(1).cells()).extracting(Comparison.Cell::status)
                .containsExactly(ResultStatus.MISSING, ResultStatus.MISSING);
    }

    @Test
    void compareNeedsTwoToFiveDifferentKnownSuppliers() {
        assertThatThrownBy(() -> service.compare(VERSION, List.of(1L, 1L))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.compare(VERSION, List.of(1L, 2L, 3L, 4L, 5L, 6L)))
                .isInstanceOf(IllegalArgumentException.class);
        when(assessments.latestFor(1L, VERSION)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.compare(VERSION, List.of(1L, 99L)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");
    }

    @Test
    void scoreCountsOptionalCriteriaByWeight() {
        var met = CriterionResult.automatic(iso9001, RequirementResult.met("ok"));
        var optionalMissing = CriterionResult.automatic(iso14001, RequirementResult.missing("yok", null));

        assertThat(SearchService.score(List.of(met, optionalMissing))).isEqualTo(75);
        assertThat(SearchService.score(List.of())).isZero();
        assertThat(SearchService.allMandatoryMet(List.of(met, optionalMissing))).isTrue();
    }

    private static DocumentSnapshot doc(String type, LocalDate expiry) {
        return new DocumentSnapshot(null, type, null, expiry, null);
    }

    /** Walks the real transitions to reach the status. */
    private static Assessment assessment(long id, long supplierId, AssessmentStatus status) {
        Assessment a = Assessment.draft(supplierId, BUYER, VERSION);
        ReflectionTestUtils.setField(a, "id", id);
        a.submit();
        a.startReview();
        if (status == AssessmentStatus.IN_REVIEW) {
            return a;
        }
        a.recordEvaluation(List.of(), List.of(), NOW);
        a.decide(status == AssessmentStatus.QUALIFIED, "Karar", NOW);
        return a;
    }
}
