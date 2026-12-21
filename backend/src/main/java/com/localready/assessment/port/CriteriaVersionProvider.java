package com.localready.assessment.port;

import java.util.List;

import com.localready.evaluation.RequirementSpec;

/**
 * What the assessment module needs from the criteria module. Implemented by the criteria module.
 *
 * <p>The assessment depends on this small interface, not on criteria entities or repositories (DIP).
 *
 * <p>Applying and reading are separate questions (issue #12): a supplier may apply only to the
 * latest published version of a criteria set that is not archived, but an existing assessment
 * keeps using its own version for ever. So {@link #requirementsOf} and {@link #ownerOrganizationOf}
 * must keep working for older and archived published versions.
 */
public interface CriteriaVersionProvider {

    /**
     * Criteria of a published version, in display order. Also works for older versions and
     * for versions of an archived set, because existing assessments are evaluated against them.
     *
     * @throws IllegalArgumentException if the version does not exist or is not published
     */
    List<RequirementSpec> requirementsOf(long criteriaVersionId);

    /**
     * Whether a supplier may start a new application on this version: it is published, it is
     * the latest published version of its criteria set, and the set is not archived.
     *
     * <p>Only {@code apply} asks this. Assessments already created on a version continue on it
     * even after a newer version is published or the set is archived.
     *
     * @throws IllegalArgumentException if the version does not exist
     */
    boolean isAvailableForNewApplication(long criteriaVersionId);

    /**
     * The buyer organization that owns the criteria set of this version.
     *
     * @throws IllegalArgumentException if the version does not exist
     */
    long ownerOrganizationOf(long criteriaVersionId);

    /**
     * How screens name this version: the criteria set's name and the version number (v1, v2...).
     * The version id is a database key and means nothing to a user. Works for every version.
     *
     * @throws IllegalArgumentException if the version does not exist
     */
    VersionLabel labelOf(long criteriaVersionId);

    /** "Welding subcontractor qualification", 2 is shown as "Welding subcontractor qualification v2". */
    record VersionLabel(String setName, int versionNumber) {
    }
}
