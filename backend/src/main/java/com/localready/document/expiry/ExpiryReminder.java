package com.localready.document.expiry;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Proof that the reminder for "{@code thresholdDays} days left" was sent for one document. */
@Entity
@Table(name = "expiry_reminder")
class ExpiryReminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long documentId;
    private int thresholdDays;
    private Instant sentAt;

    /** For JPA only. */
    protected ExpiryReminder() {
    }

    ExpiryReminder(long documentId, int thresholdDays, Instant sentAt) {
        this.documentId = documentId;
        this.thresholdDays = thresholdDays;
        this.sentAt = sentAt;
    }
}
