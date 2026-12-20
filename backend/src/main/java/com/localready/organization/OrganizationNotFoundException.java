package com.localready.organization;

/** The caller's company is not in the organizations table (e.g. a dev-profile user). Answered with 404. */
public class OrganizationNotFoundException extends RuntimeException {

    public OrganizationNotFoundException(long organizationId) {
        super("Organization " + organizationId + " not found");
    }
}
