package com.localready.criteria.web;
import com.localready.criteria.RequirementInput;
import com.localready.evaluation.*;
import jakarta.validation.constraints.*;
import java.util.Map;
public final class CriteriaRequests {
    private CriteriaRequests() {}
    public record CreateSet(@NotBlank @Size(max=200) String name, String description) {}
    public record SaveRequirement(@NotBlank @Size(max=200) String name, String description,
        @NotNull RuleType ruleType, @NotNull Map<String,Object> params, @NotNull Boolean mandatory,
        @NotNull @Min(0) @Max(10) Integer weight) {
        public RequirementInput toInput() { return new RequirementInput(name, description, ruleType, RuleParams.of(params), mandatory, weight); }
    }
}
