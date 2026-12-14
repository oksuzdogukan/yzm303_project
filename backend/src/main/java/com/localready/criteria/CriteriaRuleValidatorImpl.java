package com.localready.criteria;

import com.localready.evaluation.*;
import org.springframework.stereotype.Component;

@Component
public class CriteriaRuleValidatorImpl implements CriteriaRuleValidator {
    // @Override
    // public void validate(RuleType type, RuleParams params) {
    //     try 
    //     {
    //         RuleCatalog.getInstance().creatorFor(type).validate(params);
    //     } 
    //     catch (UnknownRuleTypeException ex) 
    //     {
    //         throw new IllegalArgumentException(ex.getMessage(), ex);
    //     } 
    //     catch (InvalidRuleParamsException ex) 
    //     {
    //         throw new IllegalArgumentException(ex.getMessage(), ex);
    //     }
    // }

    @Override
    public void validate(RuleType type, RuleParams params) {
        try 
        {
            RuleCatalog.getInstance()
                    .creatorFor(type)
                    .validate(params);
        } 
        catch (UnknownRuleTypeException ex) 
        {
            throw new IllegalArgumentException(ex.getMessage(), ex);
        }
    }
}
