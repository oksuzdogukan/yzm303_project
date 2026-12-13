package com.localready.evaluation.evaluator;

import java.util.OptionalInt;

import com.localready.evaluation.EvaluationContext;
import com.localready.evaluation.RequirementEvaluator;
import com.localready.evaluation.RequirementResult;

/**
 * ConcreteProduct for {@code MIN_EXPERIENCE_YEARS}: the supplier has at least {@code minYears}
 * years of experience. An unknown experience is MISSING, not NOT_MET: the supplier can fix it.
 */
public final class MinExperienceEvaluator implements RequirementEvaluator {

    private final int minYears;

    /** Built by {@code MinExperienceCreator}, which has already validated the parameter. */
    public MinExperienceEvaluator(int minYears) {
        this.minYears = minYears;
    }

    @Override
    public RequirementResult evaluate(EvaluationContext ctx) {
        OptionalInt years = ctx.experienceYears();
        if (years.isEmpty()) {
            return RequirementResult.missing("Years of experience not stated in the profile",
                    "Add your years of experience to your profile");
        }
        String reason = "Profile states " + years.getAsInt() + " years; at least " + minYears + " required";
        return years.getAsInt() >= minYears
                ? RequirementResult.met(reason)
                : RequirementResult.notMet(reason, null);
    }
}
