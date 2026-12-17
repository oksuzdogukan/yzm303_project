package com.localready.assessment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.localready.evaluation.policy.DecisionPolicy;
import com.localready.evaluation.policy.StrictDecisionPolicy;

class DecisionPolicyConfigTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(DecisionPolicyConfig.class);

    @Test
    void registersStrictDecisionPolicyAsTheOnlyPolicy() {
        context.run(ctx -> {
            assertThat(ctx).hasSingleBean(DecisionPolicy.class);
            assertThat(ctx.getBean(DecisionPolicy.class)).isInstanceOf(StrictDecisionPolicy.class);
        });
    }
}
