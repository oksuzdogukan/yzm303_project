package com.localready.assessment.web;

import com.localready.evaluation.ResultStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Request bodies of the assessment API. Validated with Bean Validation before the controller runs. */
final class AssessmentRequests {

    private AssessmentRequests() {
    }

    /** The supplier id is not in the body: it is taken from the login, so nobody applies for another company. */
    record Apply(@NotNull @Positive Long criteriaVersionId) {
    }

    record Override(@NotNull ResultStatus status,
                    @NotBlank @Size(max = 2000) String reason,
                    @Size(max = 2000) String requiredAction) {
    }

    record RequestChanges(@NotBlank @Size(max = 2000) String note) {
    }
}
