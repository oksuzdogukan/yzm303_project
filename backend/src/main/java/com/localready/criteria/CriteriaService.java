package com.localready.criteria;

import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.util.Objects;

@Service
@Transactional
public class CriteriaService {
    private final CriteriaSetRepository sets;
    private final CriteriaVersionRepository versions;
    private final RequirementRepository requirements;
    private final CriteriaRuleValidator validator;
    private final Clock clock;
    public CriteriaService(
        CriteriaSetRepository sets,
        CriteriaVersionRepository versions,
        RequirementRepository requirements,
        CriteriaRuleValidator validator,
        Clock clock) {
        this.sets = sets;
        this.versions = versions;
        this.requirements = requirements;
        this.validator = validator;
        this.clock = clock;
    }
    public long createSet(CurrentUser user, String name, String description) {
        return sets.save(new CriteriaSet(buyerId(user), name, description, clock.instant())).id();
    }
    public long addRequirement(CurrentUser user, long setId, long versionId, RequirementInput input) {
        CriteriaSetVersion version = editable(user, setId, versionId);
        validate(input);
        return requirements.save(version.addRequirement(input)).id();
    }
    public void replaceRequirement(CurrentUser user, long setId, long versionId, long requirementId, RequirementInput input) {
        CriteriaSetVersion version = editable(user, setId, versionId);
        validate(input);
        version.replaceRequirement(requirementId, input);
    }
    public void removeRequirement(CurrentUser user, long setId, long versionId, long requirementId) {
        requirements.delete(editable(user, setId, versionId).removeRequirement(requirementId));
    }
    public void publish(CurrentUser user, long setId, long versionId) {
        CriteriaSetVersion version = editable(user, setId, versionId);
        for (Requirement requirement : version.requirements()) {
            validate(new RequirementInput(requirement.name(), requirement.description(),
                requirement.ruleType(), requirement.params(), requirement.mandatory(), requirement.weight()));
        }
        version.publish(clock.instant());
    }
    public long createDraft(CurrentUser user, long setId) {
        CriteriaSet set = ownedLockedSet(user, setId);
        return versions.save(set.createDraftFromLatest(clock.instant())).id();
    }
    public void archive(CurrentUser user, long setId) {
        ownedLockedSet(user, setId).archive();
    }
    private void validate(RequirementInput input) {
        if (input == null) {
            throw new IllegalArgumentException(
                    "Requirement input must not be null"
            );
        }

        validator.validate(
                input.ruleType(),
                input.params()
        );
    }
    private CriteriaSetVersion editable(CurrentUser user, long setId, long versionId) {
        ownedLockedSet(user, setId);
        CriteriaSetVersion version = versions.findByIdAndCriteriaSet_Id(versionId, setId)
            .orElseThrow(() -> new CriteriaVersionNotFoundException("Criteria version not found: " + versionId));
        version.ensureEditable();
        return version;
    }
    private CriteriaSet ownedLockedSet(CurrentUser user, long setId) {
        long owner = buyerId(user);
        CriteriaSet set = sets.lockById(setId).orElseThrow(() -> new CriteriaSetNotFoundException("Criteria set not found: " + setId));
        if (!Objects.equals(set.buyerOrganizationId(), owner)) throw new ForbiddenException("Criteria set belongs to another organization");
        return set;
    }
    private long buyerId(CurrentUser user) {
        if (user == null || user.role() != UserRole.BUYER || user.organizationId() == null)
            throw new ForbiddenException("Only buyers can manage criteria sets");
        return user.organizationId();
    }
}
