package com.localready.assessment.web;

import java.time.Instant;
import java.util.List;

import com.localready.assessment.Assessment;
import com.localready.assessment.AssessmentCriterion;
import com.localready.assessment.AssessmentStatus;
import com.localready.assessment.DocumentSnapshot;
import com.localready.assessment.port.CriteriaVersionProvider.VersionLabel;
import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.ResultSource;
import com.localready.evaluation.ResultStatus;
import com.localready.evaluation.RuleType;
import com.localready.shared.audit.AuditLog;

/**
 * JSON shapes the API returns. Entities are never returned directly: the API shape stays
 * stable when the entity changes, and nothing internal (version, JPA proxies) leaks out.
 */
final class AssessmentResponses {

    private AssessmentResponses() {
    }

    /**
     * One row in a list. {@code criteriaVersionId} is the key for API calls; screens show
     * {@code criteriaSetName} and {@code criteriaVersionNumber} (v1, v2...).
     */
    record Summary(long id, long supplierId, long buyerOrganizationId, long criteriaVersionId,
                   String criteriaSetName, int criteriaVersionNumber,
                   AssessmentStatus status, Boolean qualified, Instant decidedAt) {

        static Summary of(Assessment a, VersionLabel version) {
            return new Summary(a.id(), a.supplierId(), a.buyerOrganizationId(), a.criteriaVersionId(),
                    version.setName(), version.versionNumber(),
                    a.status(), a.qualified().orElse(null), a.decidedAt().orElse(null));
        }
    }

    /** The explained decision screen (section 3.2 of the guide). */
    record Detail(long id, long supplierId, long buyerOrganizationId, long criteriaVersionId,
                  String criteriaSetName, int criteriaVersionNumber,
                  AssessmentStatus status, Instant evaluatedAt, String changeRequestNote,
                  Boolean qualified, String decisionSummary, Instant decidedAt, String suspendReason,
                  List<Criterion> criteria, List<DocumentSnapshot> documents) {

        static Detail of(Assessment a, VersionLabel version) {
            return new Detail(a.id(), a.supplierId(), a.buyerOrganizationId(), a.criteriaVersionId(),
                    version.setName(), version.versionNumber(),
                    a.status(), a.evaluatedAt().orElse(null), a.changeRequestNote().orElse(null),
                    a.qualified().orElse(null), a.decisionSummary().orElse(null), a.decidedAt().orElse(null),
                    a.suspendReason().orElse(null),
                    a.criteria().stream().map(Criterion::of).toList(), a.documentSnapshot());
        }
    }

    /**
     * One criterion: the effective result first; if a reviewer overrode it, the automatic
     * result is still shown so everyone sees what was changed.
     */
    record Criterion(Long requirementId, String name, RuleType ruleType, boolean mandatory, int weight,
                     ResultStatus status, String reason, String requiredAction, ResultSource source,
                     ResultStatus automaticStatus, String automaticReason,
                     Long overriddenBy, Instant overriddenAt) {

        static Criterion of(AssessmentCriterion row) {
            CriterionResult effective = row.effective();
            CriterionResult automatic = row.automatic();
            return new Criterion(effective.requirementId(), effective.name(), effective.ruleType(),
                    effective.mandatory(), effective.weight(),
                    effective.status(), effective.result().reason(), effective.result().requiredAction(),
                    effective.source(),
                    automatic.status(), automatic.result().reason(),
                    row.overriddenBy().orElse(null), row.overriddenAt().orElse(null));
        }
    }

    record HistoryEntry(Instant at, Long actorId, String action, String details) {

        static HistoryEntry of(AuditLog log) {
            return new HistoryEntry(log.occurredAt(), log.actorId(), log.action(), log.details());
        }
    }
}
