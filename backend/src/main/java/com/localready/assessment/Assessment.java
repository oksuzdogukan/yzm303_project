package com.localready.assessment;

import static com.localready.assessment.AssessmentStatus.CHANGES_REQUESTED;
import static com.localready.assessment.AssessmentStatus.DRAFT;
import static com.localready.assessment.AssessmentStatus.IN_REVIEW;
import static com.localready.assessment.AssessmentStatus.NOT_QUALIFIED;
import static com.localready.assessment.AssessmentStatus.QUALIFIED;
import static com.localready.assessment.AssessmentStatus.SUBMITTED;
import static com.localready.assessment.AssessmentStatus.SUSPENDED;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.localready.evaluation.CriterionResult;
import com.localready.evaluation.RequirementResult;
import com.localready.evaluation.ResultStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * A supplier's application against one criteria set version, and the reviewer's work on it.
 *
 * <p>Encapsulation is the point of this class: {@code status} has no setter. It changes only
 * through the action methods ({@link #submit()}, {@link #decide}, ...), and each of them goes
 * through {@link #moveTo}, which checks the {@link #ALLOWED} table. A move that is not in the
 * table throws {@link IllegalStateTransitionException}. The table is Figure 5 of the guide.
 *
 * <p>If the State pattern is covered in class later, each status can become its own class
 * with the same transitions; callers would not change.
 */
@Entity
@Table(name = "assessment")
public class Assessment {

    /** Allowed transitions: current status -> statuses it may move to. Same as the state diagram. */
    private static final Map<AssessmentStatus, Set<AssessmentStatus>> ALLOWED = Map.of(
            DRAFT, Set.of(SUBMITTED),
            SUBMITTED, Set.of(IN_REVIEW),
            IN_REVIEW, Set.of(CHANGES_REQUESTED, QUALIFIED, NOT_QUALIFIED),
            CHANGES_REQUESTED, Set.of(SUBMITTED),
            QUALIFIED, Set.of(SUSPENDED),
            SUSPENDED, Set.of(IN_REVIEW),
            NOT_QUALIFIED, Set.of());

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Optimistic locking: two reviewers saving the same assessment at once -> the second one fails. */
    @Version
    private long version;

    // Plain ids, not @ManyToOne: other modules' entities stay out of this class.
    // Not final because JPA needs a no-arg constructor; still no setters.
    private long supplierId;
    private long buyerOrganizationId; // owner of the criteria set; its reviewers may work on this assessment
    private long criteriaVersionId;   // the version is frozen; a new version never changes this assessment

    @Enumerated(EnumType.STRING)
    private AssessmentStatus status = DRAFT;

    // EAGER: the lists are small and always shown with the assessment. open-in-view is off,
    // so a LAZY list would fail when the controller reads it after the transaction ended.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "assessment_id", nullable = false)
    @OrderColumn(name = "position")
    private List<AssessmentCriterion> criteria = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "assessment_document_snapshot", joinColumns = @JoinColumn(name = "assessment_id"))
    @OrderColumn(name = "position")
    private List<DocumentSnapshot> documentSnapshot = new ArrayList<>();

    private Instant evaluatedAt;

    private String changeRequestNote;
    private Boolean qualified;              // null until decided
    private String decisionSummary;
    private Instant decidedAt;
    private String suspendReason;

    /** For JPA only. */
    protected Assessment() {
    }

    private Assessment(long supplierId, long buyerOrganizationId, long criteriaVersionId) {
        this.supplierId = supplierId;
        this.buyerOrganizationId = buyerOrganizationId;
        this.criteriaVersionId = criteriaVersionId;
    }

    /** A new application, not sent yet. */
    public static Assessment draft(long supplierId, long buyerOrganizationId, long criteriaVersionId) {
        return new Assessment(supplierId, buyerOrganizationId, criteriaVersionId);
    }

    // ---- actions: the only way to change status -------------------------------------------

    /** Supplier sends the draft. DRAFT -> SUBMITTED. */
    public void submit() {
        requireStatus(DRAFT, SUBMITTED);
        moveTo(SUBMITTED);
    }

    /** Supplier sends again after adding the requested documents. CHANGES_REQUESTED -> SUBMITTED. */
    public void resubmit() {
        requireStatus(CHANGES_REQUESTED, SUBMITTED);
        evaluatedAt = null;                 // documents changed: old results must not be used to decide
        moveTo(SUBMITTED);
    }

    /** Reviewer picks it up. SUBMITTED -> IN_REVIEW. */
    public void startReview() {
        requireStatus(SUBMITTED, IN_REVIEW);
        moveTo(IN_REVIEW);
    }

    /** Supplier renewed the expired document, review starts again. SUSPENDED -> IN_REVIEW. */
    public void reopenReview() {
        requireStatus(SUSPENDED, IN_REVIEW);
        suspendReason = null;
        evaluatedAt = null;                 // renewed document: evaluate again before deciding
        moveTo(IN_REVIEW);
    }

    /**
     * Stores the rule engine's results and the documents they were based on.
     * Replaces earlier results, so a resubmitted application is evaluated fresh.
     */
    public void recordEvaluation(List<CriterionResult> results, List<DocumentSnapshot> documents, Instant at) {
        requireInReview("record evaluation results");
        Objects.requireNonNull(at, "at");
        criteria.clear();
        results.forEach(result -> criteria.add(new AssessmentCriterion(result)));
        documentSnapshot.clear();
        documentSnapshot.addAll(documents);
        evaluatedAt = at;
    }

    /** Reviewer replaces one criterion's result. The reason inside {@code reviewerResult} is mandatory. */
    public void overrideResult(long requirementId, RequirementResult reviewerResult, long reviewerId, Instant at) {
        requireInReview("override a result");
        criterion(requirementId).override(reviewerResult, reviewerId, at);
    }

    /** Reviewer asks for missing documents. IN_REVIEW -> CHANGES_REQUESTED. */
    public void requestChanges(String note) {
        if (note == null || note.isBlank()) {
            throw new IllegalArgumentException("Tell the supplier what is missing");
        }
        moveTo(CHANGES_REQUESTED);
        changeRequestNote = note;
    }

    /**
     * Records the final decision. IN_REVIEW -> QUALIFIED or NOT_QUALIFIED.
     * Not allowed before evaluation, or while a manual criterion still waits for the reviewer.
     */
    public void decide(boolean qualified, String summary, Instant at) {
        AssessmentStatus target = qualified ? QUALIFIED : NOT_QUALIFIED;
        requireDecidable(target);
        if (summary == null || summary.isBlank()) {
            throw new IllegalArgumentException("Every decision needs a summary");
        }
        moveTo(target);
        this.qualified = qualified;
        this.decisionSummary = summary;
        this.decidedAt = Objects.requireNonNull(at, "at");
        this.changeRequestNote = null;
    }

    /**
     * Throws unless a decision can be made now: the assessment is in review, it was evaluated,
     * and no criterion waits for the reviewer. {@link #decide} checks the same; the service calls
     * this first, so the {@code DecisionPolicy} never sees an unevaluated assessment or a
     * PENDING_REVIEW result (the policy's contract).
     */
    public void requireReadyToDecide() {
        requireDecidable(QUALIFIED);   // QUALIFIED and NOT_QUALIFIED are allowed from the same status
    }

    private void requireDecidable(AssessmentStatus target) {
        if (status != IN_REVIEW) {
            throw new IllegalStateTransitionException(status, target);
        }
        if (evaluatedAt == null) {
            throw new AssessmentRuleException("Run the evaluation before deciding");
        }
        long pending = criteria.stream()
                .filter(c -> c.effective().status() == ResultStatus.PENDING_REVIEW)
                .count();
        if (pending > 0) {
            throw new AssessmentRuleException(pending + " criteria still wait for the reviewer");
        }
    }

    /** A mandatory document of a qualified supplier expired. QUALIFIED -> SUSPENDED. */
    public void suspend(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Suspension needs a reason");
        }
        moveTo(SUSPENDED);
        suspendReason = reason;
    }

    // ---- the single place where status changes ---------------------------------------------

    private void moveTo(AssessmentStatus next) {
        if (!ALLOWED.get(status).contains(next)) {
            throw new IllegalStateTransitionException(status, next);
        }
        status = next;
    }

    /**
     * Two actions can lead to the same status (submit and resubmit both reach SUBMITTED),
     * so the table alone cannot tell them apart. This check makes each action start where it should.
     */
    private void requireStatus(AssessmentStatus expected, AssessmentStatus target) {
        if (status != expected) {
            throw new IllegalStateTransitionException(status, target);
        }
    }

    private void requireInReview(String action) {
        if (status != IN_REVIEW) {
            throw new AssessmentRuleException("Cannot " + action + " while assessment is " + status);
        }
    }

    private AssessmentCriterion criterion(long requirementId) {
        return criteria.stream()
                .filter(c -> c.requirementId() != null && c.requirementId() == requirementId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No criterion " + requirementId + " in this assessment"));
    }

    // ---- read-only view --------------------------------------------------------------------

    public Long id() {
        return id;
    }

    public long supplierId() {
        return supplierId;
    }

    public long buyerOrganizationId() {
        return buyerOrganizationId;
    }

    public long criteriaVersionId() {
        return criteriaVersionId;
    }

    public AssessmentStatus status() {
        return status;
    }

    /** Unmodifiable; rows change only through {@link #overrideResult}. */
    public List<AssessmentCriterion> criteria() {
        return List.copyOf(criteria);
    }

    /** Effective results, the input of the decision policy. */
    public List<CriterionResult> effectiveResults() {
        return criteria.stream().map(AssessmentCriterion::effective).toList();
    }

    public List<DocumentSnapshot> documentSnapshot() {
        return List.copyOf(documentSnapshot);
    }

    public Optional<Instant> evaluatedAt() {
        return Optional.ofNullable(evaluatedAt);
    }

    public Optional<String> changeRequestNote() {
        return Optional.ofNullable(changeRequestNote);
    }

    public Optional<Boolean> qualified() {
        return Optional.ofNullable(qualified);
    }

    public Optional<String> decisionSummary() {
        return Optional.ofNullable(decisionSummary);
    }

    public Optional<Instant> decidedAt() {
        return Optional.ofNullable(decidedAt);
    }

    public Optional<String> suspendReason() {
        return Optional.ofNullable(suspendReason);
    }
}
