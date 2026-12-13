package com.localready.assessment;

/** What can happen to an assessment; written to the audit log as text. */
enum AuditAction {
    CREATED,
    SUBMITTED,
    RESUBMITTED,
    REVIEW_STARTED,
    EVALUATED,
    RESULT_OVERRIDDEN,
    CHANGES_REQUESTED,
    DECIDED,
    SUSPENDED,
    REVIEW_REOPENED
}
