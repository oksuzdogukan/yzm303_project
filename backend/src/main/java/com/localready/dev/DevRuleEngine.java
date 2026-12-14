package com.localready.dev;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.policy.Decision;
import com.localready.evaluation.policy.DecisionPolicy;

/**
 * DEV ONLY. Temporary decision policy until StrictDecisionPolicy is integrated.
 */
@Component
@Profile("dev")
class DevRuleEngine implements DecisionPolicy {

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
