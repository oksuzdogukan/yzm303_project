package com.localready.evaluation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.localready.evaluation.policy.Decision;
import com.localready.evaluation.policy.StrictDecisionPolicy;

/**
 * Golden test: the worked example of the project guide, run through the real engine.
 *
 * <p>Input: the criteria set of guide section 3.1 (same rule types and parameters) plus the
 * optional ISO 14001 row of section 3.2, and the supplier of section 3.2. "Today" is fixed at
 * 12/12/2026, the date of the reviewer's note in that table. Output: the decision table of
 * section 3.2, row by row, and its decision.
 *
 * <p>Everything here is production code: {@link RuleCatalog} (Singleton) gives the Creator,
 * the Creator's factory method builds the Evaluator (Factory Method), and
 * {@link StrictDecisionPolicy} decides. Only the inputs are written by hand. If a reason text,
 * a parameter rule or the policy changes, this test shows exactly which row moved.
 */
class GuideScenarioGoldenTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 12);

    /** Guide 3.1, plus ISO 14001 from the 3.2 table (its weight is not in the guide; we use 1). */
    private static final List<RequirementSpec> CRITERIA_SET = List.of(
            new TestRequirement(1L, "ISO 9001 valid", RuleType.DOCUMENT_VALID,
                    RuleParams.of(Map.of("documentTypes", List.of("ISO_9001"), "minRemainingDays", 30)), true, 3),
            new TestRequirement(2L, "OHS certificate (ISO 45001 or OHSAS 18001)", RuleType.DOCUMENT_VALID,
                    RuleParams.of(Map.of("documentTypes", List.of("ISO_45001", "OHSAS_18001"), "minRemainingDays", 0)),
                    true, 3),
            new TestRequirement(3L, "At least 5 years of experience", RuleType.MIN_EXPERIENCE_YEARS,
                    RuleParams.of(Map.of("years", 5)), true, 2),
            new TestRequirement(4L, "Reference projects", RuleType.MANUAL_CHECK,
                    RuleParams.of(Map.of("guidance", "At least 2 similar projects in the last 3 years")), false, 1),
            new TestRequirement(5L, "ISO 14001", RuleType.DOCUMENT_VALID,
                    RuleParams.of(Map.of("documentTypes", List.of("ISO_14001"), "minRemainingDays", 0)), false, 1));

    /** The supplier of guide 3.2: ISO 9001 until 14/08/2027, an expired OHSAS 18001, 8 years. */
    private static final EvaluationContext SUPPLIER = EvaluationContext.builder(TestRequirement.clockAt(TODAY.toString()))
            .document(new DocumentFact(101L, "ISO_9001", LocalDate.of(2024, 8, 14), LocalDate.of(2027, 8, 14)))
            .document(new DocumentFact(102L, "OHSAS_18001", LocalDate.of(2023, 10, 1), LocalDate.of(2026, 10, 1)))
            .experienceYears(8)
            .build();

    private final StrictDecisionPolicy policy = new StrictDecisionPolicy();

    @Test
    @DisplayName("Golden: the engine reproduces the automatic results of guide section 3.2")
    void automaticResultsMatchTheGuide() {
        List<CriterionResult> results = evaluate();

        assertThat(results)
                .extracting(CriterionResult::name, CriterionResult::status, r -> r.result().reason())
                .containsExactly(
                        tuple("ISO 9001 valid", ResultStatus.MET, "Valid: ISO_9001, expires 14/08/2027"),
                        tuple("OHS certificate (ISO 45001 or OHSAS 18001)", ResultStatus.NOT_MET,
                                "ISO_45001 not uploaded; OHSAS_18001 expired on 01/10/2026"),
                        tuple("At least 5 years of experience", ResultStatus.MET,
                                "Profile states 8 years; at least 5 required"),
                        tuple("Reference projects", ResultStatus.PENDING_REVIEW,
                                "Awaiting reviewer: At least 2 similar projects in the last 3 years"),
                        tuple("ISO 14001", ResultStatus.MISSING, "No document uploaded: ISO_14001"));

        // The guide's "to do" line under the table.
        assertThat(results.get(1).result().requiredAction())
                .isEqualTo("Upload a valid ISO_45001 or OHSAS_18001 document");
    }

    @Test
    @DisplayName("Golden: after the reviewer's check, the decision is the one in guide section 3.2")
    void decisionMatchesTheGuide() {
        List<CriterionResult> results = new ArrayList<>(evaluate());
        // The reviewer verifies the reference projects ("2 similar projects verified", 12/12/2026).
        // Who and when is stored by the assessment's audit trail, not by the result itself.
        results.set(3, results.get(3).overriddenByReviewer(RequirementResult.met("2 similar projects verified")));

        Decision decision = policy.decide(results);

        assertThat(decision.qualified()).isFalse();
        assertThat(decision.summary()).isEqualTo("NOT QUALIFIED: 1 mandatory criterion not met");
        assertThat(results).extracting(CriterionResult::source).containsExactly(
                ResultSource.AUTOMATIC, ResultSource.AUTOMATIC, ResultSource.AUTOMATIC,
                ResultSource.REVIEWER, ResultSource.AUTOMATIC);
    }

    @Test
    @DisplayName("Golden: uploading a valid OHS certificate turns the same supplier QUALIFIED")
    void fixingTheOnlyFailedMandatoryCriterionQualifies() {
        EvaluationContext afterUpload = EvaluationContext.builder(TestRequirement.clockAt(TODAY.toString()))
                .documents(SUPPLIER.documents())
                .document(new DocumentFact(103L, "ISO_45001", TODAY, LocalDate.of(2029, 12, 12)))
                .experienceYears(8)
                .build();
        List<CriterionResult> results = new ArrayList<>(evaluate(afterUpload));
        results.set(3, results.get(3).overriddenByReviewer(RequirementResult.met("2 similar projects verified")));

        Decision decision = policy.decide(results);

        // ISO 14001 is still missing, but it is optional (assumption A-12).
        assertThat(results.get(4).status()).isEqualTo(ResultStatus.MISSING);
        assertThat(decision.qualified()).isTrue();
        assertThat(decision.summary()).isEqualTo("QUALIFIED: all mandatory criteria met");
    }

    private static List<CriterionResult> evaluate() {
        return evaluate(SUPPLIER);
    }

    /** The same loop the assessment module runs: catalog, Creator, check. */
    private static List<CriterionResult> evaluate(EvaluationContext context) {
        return CRITERIA_SET.stream()
                .map(spec -> CriterionResult.automatic(spec,
                        RuleCatalog.getInstance().creatorFor(spec.ruleType()).check(spec, context)))
                .toList();
    }
}
