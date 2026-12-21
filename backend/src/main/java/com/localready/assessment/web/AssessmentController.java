package com.localready.assessment.web;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.localready.assessment.Assessment;
import com.localready.assessment.AssessmentService;
import com.localready.assessment.port.CriteriaVersionProvider.VersionLabel;
import com.localready.assessment.web.AssessmentResponses.Detail;
import com.localready.assessment.web.AssessmentResponses.HistoryEntry;
import com.localready.assessment.web.AssessmentResponses.Summary;
import com.localready.evaluation.RequirementResult;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import com.localready.shared.security.UserRole;

import jakarta.validation.Valid;

/**
 * REST API of the assessment workflow.
 *
 * <p>Every endpoint does the same three steps: who is calling ({@link CurrentUserProvider}),
 * may they do it ({@link AssessmentAccess}), do it ({@link AssessmentService}).
 * No business rule lives here; errors become HTTP codes in the exception handlers.
 */
@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {

    private final AssessmentService service;
    private final AssessmentAccess access;
    private final CurrentUserProvider users;

    public AssessmentController(AssessmentService service, AssessmentAccess access, CurrentUserProvider users) {
        this.service = service;
        this.access = access;
        this.users = users;
    }

    // ---- reading ---------------------------------------------------------------------------

    /** Suppliers see their own, buyers and reviewers their company's, admins all. */
    @GetMapping
    public List<Summary> list() {
        CurrentUser user = users.current();
        List<Assessment> found = switch (user.role()) {
            case ADMIN -> service.all();
            case SUPPLIER -> service.ofSupplier(user.organizationId());
            case BUYER, REVIEWER -> service.ofBuyer(user.organizationId());
        };
        // Many rows share a version: ask the criteria module once per version, not once per row.
        Map<Long, VersionLabel> labels = new HashMap<>();
        return found.stream()
                .map(a -> Summary.of(a, labels.computeIfAbsent(a.criteriaVersionId(), service::versionLabelOf)))
                .toList();
    }

    @GetMapping("/{id}")
    public Detail get(@PathVariable long id) {
        CurrentUser user = users.current();
        Assessment assessment = service.get(id);
        access.requireCanView(user, assessment);
        return detail(assessment);
    }

    @GetMapping("/{id}/history")
    public List<HistoryEntry> history(@PathVariable long id) {
        CurrentUser user = users.current();
        access.requireCanSeeHistory(user, service.get(id));
        return service.history(id).stream().map(HistoryEntry::of).toList();
    }

    // ---- supplier actions ------------------------------------------------------------------

    @PostMapping
    public ResponseEntity<Detail> apply(@Valid @RequestBody AssessmentRequests.Apply request) {
        CurrentUser user = users.current();
        access.requireRole(user, UserRole.SUPPLIER);
        Assessment created = service.apply(user.organizationId(), request.criteriaVersionId(), user.userId());
        return ResponseEntity.created(URI.create("/api/assessments/" + created.id())).body(detail(created));
    }

    @PostMapping("/{id}/submit")
    public Detail submit(@PathVariable long id) {
        CurrentUser user = supplierOf(id);
        return detail(service.submit(id, user.userId()));
    }

    @PostMapping("/{id}/resubmit")
    public Detail resubmit(@PathVariable long id) {
        CurrentUser user = supplierOf(id);
        return detail(service.resubmit(id, user.userId()));
    }

    /** Supplier renewed the expired document of a suspended assessment. */
    @PostMapping("/{id}/reopen")
    public Detail reopen(@PathVariable long id) {
        CurrentUser user = supplierOf(id);
        return detail(service.reopenReview(id, user.userId()));
    }

    // ---- reviewer actions ------------------------------------------------------------------

    @PostMapping("/{id}/start-review")
    public Detail startReview(@PathVariable long id) {
        CurrentUser user = reviewerOf(id);
        return detail(service.startReview(id, user.userId()));
    }

    @PostMapping("/{id}/evaluate")
    public Detail evaluate(@PathVariable long id) {
        CurrentUser user = reviewerOf(id);
        return detail(service.runEvaluation(id, user.userId()));
    }

    @PostMapping("/{id}/criteria/{requirementId}/override")
    public Detail override(@PathVariable long id, @PathVariable long requirementId,
                           @Valid @RequestBody AssessmentRequests.Override request) {
        CurrentUser user = reviewerOf(id);
        var result = new RequirementResult(request.status(), request.reason(), request.requiredAction());
        return detail(service.overrideResult(id, requirementId, result, user.userId()));
    }

    @PostMapping("/{id}/request-changes")
    public Detail requestChanges(@PathVariable long id,
                                 @Valid @RequestBody AssessmentRequests.RequestChanges request) {
        CurrentUser user = reviewerOf(id);
        return detail(service.requestChanges(id, request.note(), user.userId()));
    }

    @PostMapping("/{id}/decide")
    public Detail decide(@PathVariable long id) {
        CurrentUser user = reviewerOf(id);
        return detail(service.decide(id, user.userId()));
    }

    // ---- helpers ---------------------------------------------------------------------------

    private Detail detail(Assessment assessment) {
        return Detail.of(assessment, service.versionLabelOf(assessment.criteriaVersionId()));
    }

    private CurrentUser supplierOf(long id) {
        CurrentUser user = users.current();
        access.requireSupplierOf(user, service.get(id));
        return user;
    }

    private CurrentUser reviewerOf(long id) {
        CurrentUser user = users.current();
        access.requireReviewerOf(user, service.get(id));
        return user;
    }
}
