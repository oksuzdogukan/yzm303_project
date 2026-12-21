package com.localready.search;

import java.util.List;

import com.localready.assessment.AssessmentStatus;
import com.localready.evaluation.ResultStatus;

/**
 * Suppliers side by side against one criteria version (FR-12): one column per supplier,
 * one row per criterion. Screens name the version by {@code criteriaSetName} and
 * {@code criteriaVersionNumber}; {@code criteriaVersionId} is only the key.
 */
public record Comparison(long criteriaVersionId, String criteriaSetName, int criteriaVersionNumber,
                         List<Column> suppliers, List<Row> rows) {

    /** Where a column's results come from. */
    public enum Source {
        /** Stored results of the supplier's assessment, including reviewer overrides. */
        ASSESSMENT,
        /** Not assessed for this version: the rule engine ran now on current documents. Manual criteria stay PENDING_REVIEW. */
        PREVIEW
    }

    /**
     * @param score            weight of MET criteria / total weight, 0-100
     * @param allMandatoryMet  every mandatory criterion is MET in these results
     */
    public record Column(long supplierId, String name, Source source, Long assessmentId,
                         AssessmentStatus assessmentStatus, int score, boolean allMandatoryMet) {
    }

    /** {@code cells} are in the same order as {@link Comparison#suppliers()}. */
    public record Row(Long requirementId, String name, boolean mandatory, int weight, List<Cell> cells) {
    }

    public record Cell(ResultStatus status, String reason) {
    }
}
