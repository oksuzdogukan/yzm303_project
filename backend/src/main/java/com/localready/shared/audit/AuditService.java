package com.localready.shared.audit;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes the audit trail. Its only job is recording (SRP): business services call it,
 * it never decides anything.
 *
 * <p>{@code MANDATORY} propagation: an entry is written in the caller's transaction, so
 * if the business change rolls back, its audit entry rolls back too, and the other way round.
 */
@Service
public class AuditService {

    private final AuditLogRepository repository;
    private final Clock clock;

    public AuditService(AuditLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String entityType, long entityId, String action, Long actorId, String details) {
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(action, "action");
        repository.save(new AuditLog(clock.instant(), actorId, entityType, entityId, action, details));
    }

    @Transactional(readOnly = true)
    public List<AuditLog> historyOf(String entityType, long entityId) {
        return repository.findByEntityTypeAndEntityIdOrderByIdAsc(entityType, entityId);
    }
}
