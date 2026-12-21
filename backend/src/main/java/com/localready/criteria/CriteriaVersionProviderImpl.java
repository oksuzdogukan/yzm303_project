package com.localready.criteria;

import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.evaluation.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Comparator;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class CriteriaVersionProviderImpl implements CriteriaVersionProvider {
    private final CriteriaVersionRepository versions;

    public CriteriaVersionProviderImpl(CriteriaVersionRepository versions) {
        this.versions = versions;
    }

    @Override
    public List<RequirementSpec> requirementsOf(long versionId) {
        CriteriaSetVersion version = versions.findById(versionId)
            .orElseThrow(() -> unknown(versionId));
        if (version.status() != VersionStatus.PUBLISHED)
            throw new IllegalArgumentException("Criteria version is not published: " + versionId);
        return version.requirements().stream()
            .sorted(Comparator.comparingInt(Requirement::displayOrder))
            .<RequirementSpec>map(r -> new Spec(r.id(), r.name(), r.ruleType(),
                r.params(), r.mandatory(), r.weight())).toList();
    }

    @Override
    public long ownerOrganizationOf(long versionId) {
        // Draft ownership is readable: apply checks eligibility after ownership.
        return versions.ownerOf(versionId).orElseThrow(() -> unknown(versionId));
    }

    @Override
    public boolean isAvailableForNewApplication(long versionId) {
        return versions.availableForApplication(versionId).orElseThrow(() -> unknown(versionId));
    }

    @Override
    public VersionLabel labelOf(long versionId) {
        CriteriaSetVersion version = versions.findById(versionId).orElseThrow(() -> unknown(versionId));
        return new VersionLabel(version.criteriaSet().name(), version.versionNumber());
    }

    private static IllegalArgumentException unknown(long id) {
        return new IllegalArgumentException("Unknown criteria version: " + id);
    }

    private record Spec(Long id, String name, RuleType ruleType, RuleParams params,
                        boolean mandatory, int weight) implements RequirementSpec {}
}