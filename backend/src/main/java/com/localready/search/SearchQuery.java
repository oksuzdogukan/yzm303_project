package com.localready.search;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.localready.assessment.AssessmentStatus;
import com.localready.search.filter.CityFilter;
import com.localready.search.filter.HasValidDocumentFilter;
import com.localready.search.filter.NameContainsFilter;
import com.localready.search.filter.QualificationStatusFilter;
import com.localready.search.filter.SectorFilter;
import com.localready.search.filter.SupplierFilter;

/**
 * What the buyer typed in the search form. Empty fields mean "any".
 *
 * @param documentTypes every listed type must be held and valid (AND)
 * @param statuses      any of these statuses (OR)
 */
public record SearchQuery(String name, String sector, String city, List<String> documentTypes,
                          Set<AssessmentStatus> statuses) {

    public SearchQuery {
        documentTypes = documentTypes == null ? List.of() : List.copyOf(documentTypes);
        statuses = statuses == null ? Set.of() : Set.copyOf(statuses);
    }

    /** One filter object per filled-in field. Cheap profile filters first, document filters last. */
    public List<SupplierFilter> toFilters(LocalDate today) {
        List<SupplierFilter> filters = new ArrayList<>();
        if (hasText(name)) {
            filters.add(new NameContainsFilter(name));
        }
        if (hasText(sector)) {
            filters.add(new SectorFilter(sector));
        }
        if (hasText(city)) {
            filters.add(new CityFilter(city));
        }
        if (!statuses.isEmpty()) {
            filters.add(new QualificationStatusFilter(statuses));
        }
        documentTypes.stream()
                .filter(SearchQuery::hasText)
                .forEach(type -> filters.add(new HasValidDocumentFilter(type, today)));
        return filters;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
