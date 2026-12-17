package com.localready.assessment;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.localready.evaluation.policy.DecisionPolicy;
import com.localready.evaluation.policy.StrictDecisionPolicy;

/**
 * Registers the decision policy that {@link AssessmentService} uses.
 *
 * <p>The {@code evaluation} module is plain Java, so the bean is declared here, on the side
 * that uses it. To change the decision rule, return another {@link DecisionPolicy}: the
 * assessment code does not change (OCP). The same bean serves every profile, dev included.
 */
@Configuration
class DecisionPolicyConfig {

    @Bean
    DecisionPolicy decisionPolicy() {
        return new StrictDecisionPolicy();
    }
}
