package com.localready.assessment;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.assessment.port.RequirementChecker;
import com.localready.assessment.port.SupplierFactsProvider;
import com.localready.assessment.port.SupplierFactsProvider.SupplierFacts;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementSpec;

/**
 * Runs the rule engine for one supplier against one criteria version and returns the results
 * with the documents they were based on. Stores nothing.
 *
 * <p>Used by AssessmentService (results are then stored in the assessment) and by the search
 * module's comparison (a preview for suppliers who have not applied). One place, so both
 * always evaluate the same way.
 */
@Component
public class EvaluationRunner {

    private final CriteriaVersionProvider criteria;
    private final SupplierFactsProvider supplierFacts;
    private final RequirementChecker checker;
    private final Clock clock;

    public EvaluationRunner(CriteriaVersionProvider criteria, SupplierFactsProvider supplierFacts,
                            RequirementChecker checker, Clock clock) {
        this.criteria = criteria;
        this.supplierFacts = supplierFacts;
        this.checker = checker;
        this.clock = clock;
    }

    public Evaluation evaluate(long supplierId, long criteriaVersionId) {
        SupplierFacts facts = supplierFacts.factsOf(supplierId);
        EvaluationContext context = EvaluationContext.builder(clock)
                .documents(facts.documents().stream().map(DocumentSnapshot::toFact).toList())
                .experienceYears(facts.experienceYears())
                .build();

        List<CriterionResult> results = new ArrayList<>();
        for (RequirementSpec requirement : criteria.requirementsOf(criteriaVersionId)) {
            results.add(CriterionResult.automatic(requirement, checker.check(requirement, context)));
        }
        return new Evaluation(results, facts.documents());
    }

    /** Results in criteria order, and the documents used. */
    public record Evaluation(List<CriterionResult> results, List<DocumentSnapshot> documents) {

        public Evaluation {
            results = List.copyOf(results);
            documents = List.copyOf(documents);
        }
    }
}
