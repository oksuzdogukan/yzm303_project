package com.localready.assessment;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.localready.assessment.EvaluationRunner.Evaluation;
import com.localready.assessment.port.AssessmentNotifier;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.policy.Decision;
import com.localready.evaluation.policy.DecisionPolicy;
import com.localready.shared.audit.AuditLog;
import com.localready.shared.audit.AuditService;

/**
 * Runs the assessment workflow: load, call one action on {@link Assessment}, save, audit, notify.
 *
 * <p>The rules (which action is allowed when) live in {@link Assessment}, not here. This class
 * only coordinates. It knows the other modules only through the interfaces in {@code port}
 * and {@link DecisionPolicy} (DIP), so it is unit-tested with fakes.
 *
 * <p>{@code actorId} is the logged-in user's id, passed in by the controller.
 */
@Service
@Transactional
public class AssessmentService {

    static final String AUDIT_TYPE = "ASSESSMENT";

    private final AssessmentRepository assessments;
    private final CriteriaVersionProvider criteria;
    private final EvaluationRunner evaluationRunner;
    private final DecisionPolicy decisionPolicy;
    private final AuditService audit;
    private final List<AssessmentNotifier> notifiers;
    private final Clock clock;

    public AssessmentService(AssessmentRepository assessments, CriteriaVersionProvider criteria,
                             EvaluationRunner evaluationRunner, DecisionPolicy decisionPolicy, AuditService audit,
                             List<AssessmentNotifier> notifiers, Clock clock) {
        this.assessments = assessments;
        this.criteria = criteria;
        this.evaluationRunner = evaluationRunner;
        this.decisionPolicy = decisionPolicy;
        this.audit = audit;
        this.notifiers = List.copyOf(notifiers);
        this.clock = clock;
    }

    /**
     * Supplier applies to a criteria set version (FR-07). Creates a DRAFT.
     *
     * <p>Only the latest published version of a set that is not archived is open (issue #12).
     * The check happens here only: an assessment never changes version afterwards.
     */
    public Assessment apply(long supplierId, long criteriaVersionId, long actorId) {
        long buyerOrganizationId = criteria.ownerOrganizationOf(criteriaVersionId);   // 400 if the version is unknown
        if (!criteria.isAvailableForNewApplication(criteriaVersionId)) {
            throw new AssessmentRuleException("This criteria version is not open for new applications. "
                    + "Apply to the latest published version of the criteria set");
        }
        if (assessments.existsBySupplierIdAndCriteriaVersionIdAndStatusNot(
                supplierId, criteriaVersionId, AssessmentStatus.NOT_QUALIFIED)) {
            throw new AssessmentRuleException("Supplier already has an open application for this criteria version");
        }
        Assessment assessment = assessments.save(Assessment.draft(supplierId, buyerOrganizationId, criteriaVersionId));
        record(assessment, AuditAction.CREATED, actorId, "criteriaVersion=" + criteriaVersionId);
        return assessment;
    }

    public Assessment submit(long id, long actorId) {
        Assessment assessment = load(id);
        assessment.submit();
        record(assessment, AuditAction.SUBMITTED, actorId, null);
        return assessment;
    }

    public Assessment resubmit(long id, long actorId) {
        Assessment assessment = load(id);
        assessment.resubmit();
        record(assessment, AuditAction.RESUBMITTED, actorId, null);
        return assessment;
    }

    public Assessment startReview(long id, long reviewerId) {
        Assessment assessment = load(id);
        assessment.startReview();
        record(assessment, AuditAction.REVIEW_STARTED, reviewerId, null);
        return assessment;
    }

    /**
     * Runs the rule engine on every criterion (FR-08) and stores results plus a document snapshot.
     * Same steps as the "evaluate and decide" sequence diagram, up to the decision.
     */
    public Assessment runEvaluation(long id, long reviewerId) {
        Assessment assessment = load(id);
        Evaluation evaluation = evaluationRunner.evaluate(assessment.supplierId(), assessment.criteriaVersionId());
        assessment.recordEvaluation(evaluation.results(), evaluation.documents(), clock.instant());
        record(assessment, AuditAction.EVALUATED, reviewerId, evaluation.results().size() + " criteria evaluated");
        return assessment;
    }

    /** Reviewer replaces one criterion's result with a reason (FR-09). */
    public Assessment overrideResult(long id, long requirementId, RequirementResult reviewerResult, long reviewerId) {
        Assessment assessment = load(id);
        assessment.overrideResult(requirementId, reviewerResult, reviewerId, clock.instant());
        record(assessment, AuditAction.RESULT_OVERRIDDEN, reviewerId,
                "requirement=" + requirementId + " -> " + reviewerResult.status() + ": " + reviewerResult.reason());
        return assessment;
    }

    /** Reviewer asks the supplier for missing documents (FR-09). */
    public Assessment requestChanges(long id, String note, long reviewerId) {
        Assessment assessment = load(id);
        assessment.requestChanges(note);
        record(assessment, AuditAction.CHANGES_REQUESTED, reviewerId, note);
        notifiers.forEach(n -> n.changesRequested(assessment));
        return assessment;
    }

    /** Final decision from the effective results through the decision policy (FR-10). */
    public Assessment decide(long id, long reviewerId) {
        Assessment assessment = load(id);
        assessment.requireReadyToDecide();   // before the policy: it must not see PENDING_REVIEW
        Decision decision = decisionPolicy.decide(assessment.effectiveResults());
        assessment.decide(decision.qualified(), decision.summary(), clock.instant());
        record(assessment, AuditAction.DECIDED, reviewerId, decision.summary());
        notifiers.forEach(n -> n.decided(assessment));
        return assessment;
    }

    /**
     * A mandatory document expired (FR-11). Called by the daily expiry job.
     *
     * @param actorId {@code null} when the system does it
     */
    public Assessment suspend(long id, String reason, Long actorId) {
        Assessment assessment = load(id);
        assessment.suspend(reason);
        record(assessment, AuditAction.SUSPENDED, actorId, reason);
        notifiers.forEach(n -> n.suspended(assessment));
        return assessment;
    }

    /** Supplier renewed the document; review starts again. */
    public Assessment reopenReview(long id, long actorId) {
        Assessment assessment = load(id);
        assessment.reopenReview();
        record(assessment, AuditAction.REVIEW_REOPENED, actorId, null);
        return assessment;
    }

    @Transactional(readOnly = true)
    public Assessment get(long id) {
        return load(id);
    }

    @Transactional(readOnly = true)
    public List<Assessment> ofSupplier(long supplierId) {
        return assessments.findBySupplierIdOrderByIdDesc(supplierId);
    }

    @Transactional(readOnly = true)
    public List<Assessment> ofBuyer(long buyerOrganizationId) {
        return assessments.findByBuyerOrganizationIdOrderByIdDesc(buyerOrganizationId);
    }

    @Transactional(readOnly = true)
    public List<Assessment> all() {
        return assessments.findAllByOrderByIdDesc();
    }

    /** Audit trail of one assessment, oldest first. */
    @Transactional(readOnly = true)
    public List<AuditLog> history(long id) {
        load(id);
        return audit.historyOf(AUDIT_TYPE, id);
    }

    /** The newest assessment of a supplier for one criteria version, if any. */
    @Transactional(readOnly = true)
    public Optional<Assessment> latestFor(long supplierId, long criteriaVersionId) {
        return assessments.findFirstBySupplierIdAndCriteriaVersionIdOrderByIdDesc(supplierId, criteriaVersionId);
    }

    /** Qualified assessments of a supplier; the expiry job checks these. */
    @Transactional(readOnly = true)
    public List<Assessment> qualifiedOf(long supplierId) {
        return assessments.findBySupplierIdAndStatus(supplierId, AssessmentStatus.QUALIFIED);
    }

    /** Is this document in the snapshot of an evaluation by this buyer? Then the buyer's users may open the file. */
    @Transactional(readOnly = true)
    public boolean usedDocument(long buyerOrganizationId, long supplierId, long documentId) {
        return assessments.existsWithDocument(buyerOrganizationId, supplierId, documentId);
    }

    private Assessment load(long id) {
        return assessments.findById(id).orElseThrow(() -> new AssessmentNotFoundException(id));
    }

    private void record(Assessment assessment, AuditAction action, Long actorId, String details) {
        audit.record(AUDIT_TYPE, assessment.id(), action.name(), actorId, details);
    }
}
