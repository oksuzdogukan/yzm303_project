package com.localready.document;

/** Worked out from the expiry date, never stored or entered by a user (FR-04). */
public enum DocumentStatus {
    VALID,
    /** Still valid, but expires within {@link Document#EXPIRING_SOON_DAYS} days. */
    EXPIRING_SOON,
    EXPIRED
}
