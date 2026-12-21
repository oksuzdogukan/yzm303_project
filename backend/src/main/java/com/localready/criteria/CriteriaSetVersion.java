package com.localready.criteria;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "criteria_set_versions")
public class CriteriaSetVersion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criteria_set_id", nullable = false) private CriteriaSet criteriaSet;
    @Column(name = "version_number", nullable = false) private int versionNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private VersionStatus status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "published_at") private Instant publishedAt;
    @OneToMany(mappedBy = "version", cascade = CascadeType.PERSIST)
    @OrderBy("displayOrder ASC") private List<Requirement> requirements = new ArrayList<>();
    protected CriteriaSetVersion() {}
    CriteriaSetVersion(CriteriaSet set, int number, Instant now) {
        criteriaSet = Objects.requireNonNull(set); versionNumber = number;
        createdAt = Objects.requireNonNull(now); status = VersionStatus.DRAFT;
    }
    public Long id() { return id; }
    public int versionNumber() { return versionNumber; }
    CriteriaSet criteriaSet() { return criteriaSet; }
    public VersionStatus status() { return status; }
    public Instant createdAt() { return createdAt; }
    public Instant publishedAt() { return publishedAt; }
    public List<Requirement> requirements() { return List.copyOf(requirements); }
    void publish(Instant now) {
        ensureEditable();
        Objects.requireNonNull(now);
        if (requirements.isEmpty()) throw new InvalidVersionStateException("Cannot publish an empty version");
        if (now.isBefore(createdAt)) throw new InvalidVersionStateException("Publication time precedes creation time");
        publishedAt = now;
        status = VersionStatus.PUBLISHED;
    }
    CriteriaSetVersion copyAsDraft(int number, Instant now) {
        criteriaSet.ensureActive();
        if (status != VersionStatus.PUBLISHED)
            throw new InvalidVersionStateException("Only published versions can be copied");
        if (number <= versionNumber) throw new IllegalArgumentException("New version number must be greater");
        CriteriaSetVersion draft = new CriteriaSetVersion(criteriaSet, number, now);
        requirements.stream().sorted(Comparator.comparingInt(Requirement::displayOrder))
            .forEach(r -> draft.requirements.add(new Requirement(draft,
                new RequirementInput(r.name(), r.description(), r.ruleType(), r.params(), r.mandatory(), r.weight()),
                r.displayOrder())));
        return draft;
    }
    void ensureEditable() {
        if (status != VersionStatus.DRAFT) throw new ImmutableVersionException("Published versions cannot be edited");
        criteriaSet.ensureActive();
    }
    Requirement addRequirement(RequirementInput input) {
        ensureEditable();
        int order = Math.addExact(requirements.stream().mapToInt(Requirement::displayOrder).max().orElse(-1), 1);
        Requirement requirement = new Requirement(this, input, order);
        requirements.add(requirement); return requirement;
    }
    Requirement replaceRequirement(long id, RequirementInput input) {
        ensureEditable(); Requirement r = findRequirement(id); r.replace(input); return r;
    }
    Requirement removeRequirement(long id) {
        ensureEditable(); Requirement r = findRequirement(id); requirements.remove(r); return r;
    }
    private Requirement findRequirement(long id) {
        return requirements.stream().filter(r -> Objects.equals(r.id(), id)).findFirst()
            .orElseThrow(() -> new RequirementNotFoundException("Requirement not found: " + id));
    }
}
