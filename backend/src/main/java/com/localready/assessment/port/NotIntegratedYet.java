

package com.localready.assessment.port;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.localready.evaluation.policy.DecisionPolicy;

/**
 * Temporary stand-ins so the application starts before the other modules are merged.
 *
 * <p>Each bean fails loudly if called. When a module adds its real implementation
 * (as a Spring bean), its owner deletes the matching method here; otherwise Spring
 * reports two candidate beans at startup.
 * <ul>
 *   <li>{@link DecisionPolicy}: StrictDecisionPolicy (Ali)</li>
 *   <li>{@link SupplierFactsProvider}: document + organization modules (Tunahan / Berivan)</li>
 * </ul>
 */
@Configuration
@Profile("!dev")   // in the dev profile, com.localready.dev provides fakes instead
class NotIntegratedYet {

    @Bean
    DecisionPolicy decisionPolicy() {
        return results -> {
            throw notYet("decision policy (StrictDecisionPolicy)");
        };
    }

    @Bean
    SupplierFactsProvider supplierFactsProvider() {
        return supplierId -> {
            throw notYet("document / organization");
        };
    }

    private static UnsupportedOperationException notYet(String module) {
        return new UnsupportedOperationException("The " + module + " module is not integrated yet");
    }
}