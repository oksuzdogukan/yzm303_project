package com.localready.search.web;

import java.util.List;
import java.util.Set;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.localready.assessment.AssessmentStatus;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.search.Comparison;
import com.localready.search.SearchQuery;
import com.localready.search.SearchService;
import com.localready.search.SearchService.SupplierMatch;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import com.localready.shared.security.ForbiddenException;
import com.localready.shared.security.UserRole;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Buyer-side search and comparison. Suppliers cannot search other suppliers.
 *
 * <pre>
 * GET  /api/suppliers/search?sector=Kaynak&amp;city=Kocaeli&amp;documentType=ISO_9001&amp;status=QUALIFIED
 * POST /api/suppliers/compare  {"criteriaVersionId": 20, "supplierIds": [10, 11]}
 * </pre>
 */
@RestController
@RequestMapping("/api/suppliers")
public class SearchController {

    private final SearchService search;
    private final CriteriaVersionProvider criteria;
    private final CurrentUserProvider users;

    public SearchController(SearchService search, CriteriaVersionProvider criteria, CurrentUserProvider users) {
        this.search = search;
        this.criteria = criteria;
        this.users = users;
    }

    @GetMapping("/search")
    public List<SupplierMatch> search(@RequestParam(required = false) String name,
                                      @RequestParam(required = false) String sector,
                                      @RequestParam(required = false) String city,
                                      @RequestParam(name = "documentType", required = false) List<String> documentTypes,
                                      @RequestParam(name = "status", required = false) Set<AssessmentStatus> statuses) {
        CurrentUser user = buyerSide();
        return search.search(new SearchQuery(name, sector, city, documentTypes, statuses), user.organizationId());
    }

    @PostMapping("/compare")
    public Comparison compare(@Valid @RequestBody CompareRequest request) {
        CurrentUser user = buyerSide();
        // a buyer compares only against their own company's criteria
        if (!user.is(UserRole.ADMIN) && !user.belongsTo(criteria.ownerOrganizationOf(request.criteriaVersionId()))) {
            throw new ForbiddenException("Not your company's criteria set");
        }
        return search.compare(request.criteriaVersionId(), request.supplierIds());
    }

    private CurrentUser buyerSide() {
        CurrentUser user = users.current();
        if (user.is(UserRole.SUPPLIER)) {
            throw new ForbiddenException("Search is for buyers");
        }
        return user;
    }

    record CompareRequest(@NotNull @Positive Long criteriaVersionId,
                          @NotNull @Size(min = 2, max = 5) List<@NotNull Long> supplierIds) {
    }
}
