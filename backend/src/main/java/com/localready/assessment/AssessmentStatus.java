package com.localready.assessment;

/**
 * Where an assessment is in its life. Which status may follow which is decided
 * only by {@link Assessment}, never by the caller (see Figure 5 in the guide).
 */
public enum AssessmentStatus {

    /** Created by the supplier, not sent yet. */
    DRAFT,

    /** Sent to the buyer, waiting for a reviewer. */
    SUBMITTED,

    /** A reviewer is evaluating it; results can be recorded and overridden only here. */
    IN_REVIEW,

    /** The reviewer asked the supplier for missing documents. */
    CHANGES_REQUESTED,

    /** All mandatory criteria met. */
    QUALIFIED,

    /** At least one mandatory criterion not met. Final. */
    NOT_QUALIFIED,

    /** Was qualified, but a mandatory document expired. */
    SUSPENDED
}
