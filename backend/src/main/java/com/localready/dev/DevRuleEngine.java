package com.localready.dev;

import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.localready.assessment.port.RequirementChecker;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RequirementSpec;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.policy.Decision;
import com.localready.evaluation.policy.DecisionPolicy;

/**
 * DEV ONLY. A plain switch-based stand-in for Ali's evaluators, Yaman's RuleCatalog and
 * StrictDecisionPolicy, just enough for the demo. The real engine uses Factory Method instead
 * of this switch; do not copy this design.
 */
@Component
@Profile("dev")
class DevRuleEngine implements RequirementChecker, DecisionPolicy {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public RequirementResult check(RequirementSpec requirement, EvaluationContext ctx) {
        var params = requirement.params();
        return switch (requirement.ruleType()) {
            case DOCUMENT_VALID -> {
                List<String> types = params.requireStringList("documentTypes");
                int minDays = params.requireNonNegativeInt("minRemainingDays");
                var valid = ctx.findValidDocument(types, minDays);
                if (valid.isPresent()) {
                    var d = valid.get();
                    yield RequirementResult.met(d.typeCode() + " valid"
                            + (d.expires() ? ", expires " + d.expiryDate().format(DATE) : ""));
                }
                if (!ctx.hasAnyDocument(types)) {
                    yield RequirementResult.missing(String.join(" / ", types) + " not uploaded",
                            "Upload a valid " + String.join(" or ", types) + " document");
                }
                var best = ctx.documentsOf(types).getFirst();
                yield RequirementResult.notMet(best.typeCode() + " not sufficient, expires "
                                + best.expiryDate().format(DATE) + " (at least " + minDays + " days required)",
                        "Renew the document and upload it again");
            }
            case MIN_EXPERIENCE_YEARS -> {
                int years = params.requireNonNegativeInt("years");
                var stated = ctx.experienceYears();
                if (stated.isEmpty()) {
                    yield RequirementResult.missing("No years of experience in the profile", "Add your years of experience to your profile");
                }
                yield stated.getAsInt() >= years
                        ? RequirementResult.met(stated.getAsInt() + " years in the profile")
                        : RequirementResult.notMet(stated.getAsInt() + " years in the profile, at least " + years + " required", null);
            }
            case MANUAL_CHECK -> RequirementResult.pendingReview(params.requireString("guidance"));
        };
    }

    @Override
    public Decision decide(List<CriterionResult> results) {
        long failed = results.stream()
                .filter(CriterionResult::mandatory)
                .filter(r -> r.status() != ResultStatus.MET)
                .count();
        return failed == 0
                ? new Decision(true, "QUALIFIED: all mandatory criteria met")
                : new Decision(false, "NOT QUALIFIED: " + failed + " mandatory " + (failed == 1 ? "criterion" : "criteria") + " not met");
    }
}
