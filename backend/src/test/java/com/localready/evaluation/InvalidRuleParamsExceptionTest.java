package com.localready.evaluation;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.localready.shared.web.ApiExceptionHandler;

/** Shared contracts, decision 10.2: bad rule parameters are the caller's mistake, so the API answers 400, not 500. */
class InvalidRuleParamsExceptionTest {

    @Test
    @DisplayName("is an IllegalArgumentException, so the shared exception handler can map it")
    void isAnIllegalArgumentException() {
        assertThatThrownBy(() -> RuleParams.of(Map.of()).requireInt("years"))
                .isInstanceOf(InvalidRuleParamsException.class)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("'years'");
    }

    @Test
    @DisplayName("reaches the client as 400 Bad Request with the parameter problem as the detail")
    void answersBadRequestOverHttp() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new BadParamsController())
                .setControllerAdvice(new ApiExceptionHandler())
                .build();

        mvc.perform(get("/bad-params"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail", containsString("'years'")));
    }

    /** Stands in for any endpoint that reads rule parameters, e.g. saving a criterion. */
    @RestController
    static class BadParamsController {

        @GetMapping("/bad-params")
        public int badParams() {
            return RuleParams.of(Map.of()).requireInt("years");
        }
    }
}
