package com.localready.evaluation;

/** Who produced a criterion's result. */
public enum ResultSource {

    /** The rule engine evaluated it. */
    AUTOMATIC,

    /** A reviewer entered or overrode it, with a reason. */
    REVIEWER
}
