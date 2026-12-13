package com.localready.assessment.web;

import org.springframework.stereotype.Component;

import com.localready.assessment.Assessment;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

/**
 * Who may do what with an assessment (NFR-01). One class, so all access rules are read in one place:
 * <ul>
 *   <li>Supplier: only their own company's assessments; applies, submits, resubmits, reopens.</li>
 *   <li>Reviewer: only assessments of their own buyer company; reviews, evaluates, overrides, decides.</li>
 *   <li>Buyer: reads their own company's assessments.</li>
 *   <li>Admin: reads everything.</li>
 * </ul>
 */
@Component
public class AssessmentAccess {

    public void requireRole(CurrentUser user, UserRole role) {
        if (!user.is(role)) {
            throw new ForbiddenException("Only " + role + " users may do this");
        }
    }

    /** The user is a supplier and the assessment belongs to their company. */
    public void requireSupplierOf(CurrentUser user, Assessment assessment) {
        if (!(user.is(UserRole.SUPPLIER) && user.belongsTo(assessment.supplierId()))) {
            throw new ForbiddenException("Not your company's assessment");
        }
    }

    /** The user is a reviewer of the buyer company that owns the criteria. */
    public void requireReviewerOf(CurrentUser user, Assessment assessment) {
        if (!(user.is(UserRole.REVIEWER) && user.belongsTo(assessment.buyerOrganizationId()))) {
            throw new ForbiddenException("Only reviewers of the buyer company may do this");
        }
    }

    public void requireCanView(CurrentUser user, Assessment assessment) {
        if (!canView(user, assessment)) {
            throw new ForbiddenException("Not your company's assessment");
        }
    }

    public boolean canView(CurrentUser user, Assessment assessment) {
        return switch (user.role()) {
            case ADMIN -> true;
            case SUPPLIER -> user.belongsTo(assessment.supplierId());
            case BUYER, REVIEWER -> user.belongsTo(assessment.buyerOrganizationId());
        };
    }

    /** The audit trail is internal to the buyer side; suppliers see the decision, not who did what. */
    public void requireCanSeeHistory(CurrentUser user, Assessment assessment) {
        if (user.is(UserRole.SUPPLIER) || !canView(user, assessment)) {
            throw new ForbiddenException("History is visible to the buyer company only");
        }
    }
}
