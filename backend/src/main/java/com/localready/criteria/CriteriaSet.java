package com.localready.criteria;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "criteria_sets")
public class CriteriaSet {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "buyer_organization_id", nullable = false)
    private Long buyerOrganizationId;
    @Column(nullable = false, length = 200) private String name;
    @Column(nullable = false, columnDefinition = "text") private String description;
    @Column(nullable = false) private boolean archived;
    @OneToMany(mappedBy = "criteriaSet", cascade = CascadeType.PERSIST)
    @OrderBy("versionNumber ASC")
    private List<CriteriaSetVersion> versions = new ArrayList<>();
    protected CriteriaSet() {}
    public CriteriaSet(long owner, String name, String description, Instant now) {
        if (owner <= 0) throw new IllegalArgumentException("Invalid buyer organization ID");
        this.buyerOrganizationId = owner;
        this.name = CriteriaValidation.name(name);
        this.description = CriteriaValidation.description(description);
        versions.add(new CriteriaSetVersion(this, 1, now));
    }
    public Long id() { return id; }
    public Long buyerOrganizationId() { return buyerOrganizationId; }
    public String name() { return name; }
    public String description() { return description; }
    public boolean archived() { return archived; }
    public List<CriteriaSetVersion> versions() { return List.copyOf(versions); }
    void ensureActive() {
        if (archived) throw new InvalidVersionStateException("Criteria set is archived");
    }
}
