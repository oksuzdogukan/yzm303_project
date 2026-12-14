package com.localready.criteria;

import com.localready.criteria.web.CriteriaResponses.OpenSet;
import com.localready.criteria.web.CriteriaResponses.SetSummary;
import com.localready.criteria.web.CriteriaResponses.VersionDetail;
import com.localready.criteria.web.CriteriaResponses.VersionSummary;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CriteriaQueryService {
    private final CriteriaSetRepository sets;
    private final CriteriaVersionRepository versions;

    public CriteriaQueryService(CriteriaSetRepository sets, CriteriaVersionRepository versions) {
        this.sets = sets;
        this.versions = versions;
    }

    public List<SetSummary> list(CurrentUser user) {
        requireRole(user, UserRole.BUYER);
        return sets.findByBuyerOrganizationIdOrderByIdAsc(user.organizationId())
                .stream()
                .map(SetSummary::of)
                .toList();
    }

    public SetSummary get(CurrentUser user, long setId) {
        return SetSummary.of(owned(user, setId));
    }

    public List<VersionSummary> versions(CurrentUser user, long setId) {
        return owned(user, setId).versions().stream()
                .map(VersionSummary::of)
                .toList();
    }

    public VersionDetail version(CurrentUser user, long setId, long versionId) {
        owned(user, setId);
        CriteriaSetVersion version = versions.findByIdAndCriteriaSet_Id(versionId, setId)
                .orElseThrow(() -> new CriteriaVersionNotFoundException(
                        "Criteria version not found: " + versionId));
        return VersionDetail.of(version);
    }

    public List<OpenSet> open(CurrentUser user) {
        requireRole(user, UserRole.SUPPLIER);
        return sets.findByArchivedFalseOrderByIdAsc().stream()
                .flatMap(set -> set.versions().stream()
                        .filter(version -> version.status() == VersionStatus.PUBLISHED)
                        .max(Comparator.comparingInt(CriteriaSetVersion::versionNumber))
                        .stream()
                        .map(version -> new OpenSet(
                                set.id(), set.buyerOrganizationId(), set.name(),
                                set.description(), version.id(), version.versionNumber())))
                .toList();
    }

    private CriteriaSet owned(CurrentUser user, long id) {
        requireRole(user, UserRole.BUYER);
        CriteriaSet set = sets.findById(id)
                .orElseThrow(() -> new CriteriaSetNotFoundException("Criteria set not found: " + id));
        if (!user.belongsTo(set.buyerOrganizationId())) {
            throw new ForbiddenException("Criteria set belongs to another organization");
        }
        return set;
    }

    private void requireRole(CurrentUser user, UserRole role) {
        if (user == null || user.role() != role || user.organizationId() == null) {
            throw new ForbiddenException("This operation requires role " + role);
        }
    }
}
