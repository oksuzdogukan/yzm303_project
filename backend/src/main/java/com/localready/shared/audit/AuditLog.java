package com.localready.shared.audit;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One audit entry: who did what, when, to which record (FR-13). Written once, never changed. */
@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Instant occurredAt;
    private Long actorId;          // null = the system itself, e.g. the daily expiry job
    private String entityType;     // e.g. "ASSESSMENT"
    private long entityId;
    private String action;         // e.g. "SUBMITTED", "RESULT_OVERRIDDEN"
    private String details;

    /** For JPA only. */
    protected AuditLog() {
    }

    AuditLog(Instant occurredAt, Long actorId, String entityType, long entityId, String action, String details) {
        this.occurredAt = occurredAt;
        this.actorId = actorId;
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.details = details;
    }

    public Long id() { return id; }
    public Instant occurredAt() { return occurredAt; }
    public Long actorId() { return actorId; }
    public String entityType() { return entityType; }
    public long entityId() { return entityId; }
    public String action() { return action; }
    public String details() { return details; }
}
