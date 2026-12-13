package com.localready.criteria;
import com.localready.criteria.web.CriteriaResponses.*;
import com.localready.shared.security.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service
@Transactional(readOnly = true)
public class CriteriaQueryService {
    private final CriteriaSetRepository sets;
    private final CriteriaVersionRepository versions;
    public CriteriaQueryService(CriteriaSetRepository sets, CriteriaVersionRepository versions) { this.sets = sets; this.versions = versions; }
    public List<SetSummary> list(CurrentUser user) {
        requireRole(user, UserRole.BUYER);
        return sets.findByBuyerOrganizationIdOrderByIdAsc(user.organizationId()).stream().map(SetSummary::of).toList();
    }
    public SetSummary get(CurrentUser user, long setId) { return SetSummary.of(owned(user, setId)); }
    public List<VersionSummary> versions(CurrentUser user, long setId) { return owned(user, setId).versions().stream().map(VersionSummary::of).toList(); }
    public VersionDetail version(CurrentUser user, long setId, long versionId) {
        owned(user, setId);
        return VersionDetail.of(versions.findByIdAndCriteriaSet_Id(versionId, setId).orElseThrow(() -> new CriteriaVersionNotFoundException("Criteria version not found: " + versionId)));
    }
    public List<OpenSet> open(CurrentUser user) {
        requireRole(user, UserRole.SUPPLIER);
        return sets.findByArchivedFalseOrderByIdAsc().stream().flatMap(s -> s.versions().stream()
            .filter(v -> v.status() == VersionStatus.PUBLISHED).max(Comparator.comparingInt(CriteriaSetVersion::versionNumber))
            .stream().map(v -> new OpenSet(s.id(), s.buyerOrganizationId(), s.name(), s.description(), v.id(), v.versionNumber()))).toList();
    }
    private CriteriaSet owned(CurrentUser user, long id) {
        requireRole(user, UserRole.BUYER);
        CriteriaSet s = sets.findById(id).orElseThrow(() -> new CriteriaSetNotFoundException("Criteria set not found: " + id));
        if (!user.belongsTo(s.buyerOrganizationId())) throw new ForbiddenException("Criteria set belongs to another organization");
        return s;
    }
    private void requireRole(CurrentUser user, UserRole role) {
        if (user == null || user.role() != role || user.organizationId() == null) throw new ForbiddenException("This operation requires role " + role);
    }
}
