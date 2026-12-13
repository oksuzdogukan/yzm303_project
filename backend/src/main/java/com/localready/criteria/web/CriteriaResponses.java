package com.localready.criteria.web;
import com.localready.criteria.*;
import com.localready.evaluation.RuleType;
import java.time.Instant;
import java.util.*;
public final class CriteriaResponses {
    private CriteriaResponses() {}
    public record SetSummary(Long id, String name, String description, boolean archived, Long latestPublishedVersionId) {
        public static SetSummary of(CriteriaSet s) {
            return new SetSummary(s.id(), s.name(), s.description(), s.archived(), s.versions().stream()
                .filter(v -> v.status() == VersionStatus.PUBLISHED).max(Comparator.comparingInt(CriteriaSetVersion::versionNumber))
                .map(CriteriaSetVersion::id).orElse(null));
        }
    }
    public record VersionSummary(Long id, int versionNumber, VersionStatus status, Instant createdAt, Instant publishedAt) {
        public static VersionSummary of(CriteriaSetVersion v) { return new VersionSummary(v.id(), v.versionNumber(), v.status(), v.createdAt(), v.publishedAt()); }
    }
    public record RequirementView(Long id, String name, String description, RuleType ruleType, Map<String,Object> params, boolean mandatory, int weight, int displayOrder) {
        public static RequirementView of(Requirement r) { return new RequirementView(r.id(), r.name(), r.description(), r.ruleType(), r.params().asMap(), r.mandatory(), r.weight(), r.displayOrder()); }
    }
    public record VersionDetail(Long id, int versionNumber, VersionStatus status, Instant createdAt, Instant publishedAt, List<RequirementView> requirements) {
        public static VersionDetail of(CriteriaSetVersion v) { return new VersionDetail(v.id(), v.versionNumber(), v.status(), v.createdAt(), v.publishedAt(), v.requirements().stream().map(RequirementView::of).toList()); }
    }
    public record OpenSet(Long id, Long buyerOrganizationId, String name, String description, Long latestPublishedVersionId, int versionNumber) {}
    public record Created(long id) {}
}
