package com.localready.evaluation.policy;

import java.util.Objects;

/**
 * Final verdict of an assessment and a one-line summary the supplier and buyer can read,
 * e.g. "NOT QUALIFIED: 1 mandatory criterion not met".
 */
public record Decision(boolean qualified, String summary) {

    public Decision {
        Objects.requireNonNull(summary, "summary");
        if (summary.isBlank()) {
            throw new IllegalArgumentException("Every decision needs a summary");
        }
    }
}
