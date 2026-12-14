package com.localready.evaluation;

/** Outcome of checking one criterion. */
public enum ResultStatus {

    /** The criterion is satisfied. */
    MET,

    /** Evidence exists but is not good enough, e.g. the certificate has expired. */
    NOT_MET,

    /** The required evidence was never provided, e.g. no document of that type. */
    MISSING,

    /** The system cannot decide; a reviewer has to look at it. */
    PENDING_REVIEW
}
