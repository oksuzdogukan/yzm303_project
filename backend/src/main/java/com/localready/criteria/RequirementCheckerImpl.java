package com.localready.criteria;

import com.localready.assessment.port.RequirementChecker;
import com.localready.evaluation.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!dev")
public class RequirementCheckerImpl implements RequirementChecker {
    @Override
    public RequirementResult check(RequirementSpec spec, EvaluationContext context) {
        return RuleCatalog.getInstance().creatorFor(spec.ruleType()).check(spec, context);
    }
}