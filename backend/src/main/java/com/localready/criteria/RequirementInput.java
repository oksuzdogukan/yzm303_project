package com.localready.criteria;

import com.localready.evaluation.RuleType;
import com.localready.evaluation.RuleParams;
import java.util.Objects;

public record RequirementInput(String name, String description, RuleType ruleType,
                               RuleParams params, boolean mandatory, int weight) {
    public RequirementInput {
        name = CriteriaValidation.name(name);
        description = CriteriaValidation.description(description);
        if (ruleType == null || params == null) throw new IllegalArgumentException("Rule type and parameters are required");
        weight = CriteriaValidation.weight(weight);
    }
}
