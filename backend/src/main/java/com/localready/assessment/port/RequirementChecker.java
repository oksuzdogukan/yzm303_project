package com.localready.assessment.port;

import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.RequirementSpec;

/**
 * Runs the rule engine for one criterion. The real implementation is one line:
 * {@code RuleCatalog.getInstance().creatorFor(spec.ruleType()).check(spec, ctx)}.
 *
 * <p>Behind an interface so AssessmentService can be unit-tested with a fake checker.
 */
public interface RequirementChecker {

    RequirementResult check(RequirementSpec requirement, EvaluationContext context);
}
