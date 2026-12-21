package com.localready.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.localready.organization.Role;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The password length rule on sign-up (A-21, desk research D-12): 15 to 72 characters. */
class RegisterRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<ConstraintViolation<RegisterRequest>> check(String password) {
        return validator.validate(new RegisterRequest("ali@abc.com", password, "Ali Veli",
                Role.SUPPLIER, "ABC Kaynak"));
    }

    @Test
    void fourteenCharactersAreTooShort() {
        assertThat(check("abcdefghijklmn")).extracting(v -> v.getPropertyPath().toString())
                .containsExactly("password");
    }

    @Test
    void fifteenCharactersAreEnough() {
        assertThat(check("abcdefghijklmno")).isEmpty();
    }

    @Test
    void seventyTwoIsTheMaximum() {
        assertThat(check("a".repeat(72))).isEmpty();
        assertThat(check("a".repeat(73))).isNotEmpty();
    }

    @Test
    void noCompositionRules() {
        // letters only, no digit or symbol: allowed, as NIST asks
        assertThat(check("correcthorsebatterystaple")).isEmpty();
    }
}
