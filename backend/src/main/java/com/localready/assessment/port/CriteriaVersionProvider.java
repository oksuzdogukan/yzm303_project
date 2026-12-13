package com.localready.assessment.port;

import java.util.List;

import com.localready.evaluation.RequirementSpec;

/**
 * What the assessment module needs from the criteria module. Implemented by the criteria module.
 *
 * <p>The assessment depends on this small interface, not on criteria entities or repositories (DIP).
 */
public interface CriteriaVersionProvider {

    /**
     * Criteria of a published version, in display order.
     *
     * @throws IllegalArgumentException if the version does not exist or is not published
     */
    List<RequirementSpec> requirementsOf(long criteriaVersionId);

    /**
     * The buyer organization that owns the criteria set of this version.
     *
     * @throws IllegalArgumentException if the version does not exist
     */
    long ownerOrganizationOf(long criteriaVersionId);
}
