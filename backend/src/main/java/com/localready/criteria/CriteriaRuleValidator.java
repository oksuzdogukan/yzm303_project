package com.localready.criteria;

import com.localready.evaluation.RuleType;
import com.localready.evaluation.RuleParams;
/** Internal seam; Stage 11 adapter delegates to RuleCatalog. */
public interface CriteriaRuleValidator {
    void validate(RuleType type, RuleParams params);
}
