package com.localready.criteria;
import com.localready.evaluation.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class CriteriaDomainTest {
    private CriteriaSet set() { return new CriteriaSet(25L, "Suppliers", "", Instant.EPOCH); }
    private RequirementInput input(int weight) { return new RequirementInput("Experience", "", RuleType.MIN_EXPERIENCE_YEARS, RuleParams.of(Map.of("years", 5)), true, weight); }
    @Test void createsInitialDraft() {
        var set = set(); assertEquals(1, set.versions().size());
        var version = set.versions().getFirst(); assertEquals(1, version.versionNumber());
        assertEquals(VersionStatus.DRAFT, version.status()); assertNull(version.publishedAt());
    }
    @Test void addsOrderedRequirements() {
        var version = set().versions().getFirst(); var a = version.addRequirement(input(0)); var b = version.addRequirement(input(10));
        assertEquals(0, a.displayOrder()); assertEquals(1, b.displayOrder()); assertEquals(5, a.params().requireInt("years"));
        assertThrows(UnsupportedOperationException.class, () -> version.requirements().clear());
    }
    @Test void rejectsInvalidWeightsAndNames() {
        assertThrows(IllegalArgumentException.class, () -> input(11));
        assertThrows(IllegalArgumentException.class, () -> input(-1));
        assertThrows(IllegalArgumentException.class, () -> new CriteriaSet(25L, " ", "", Instant.EPOCH));
    }
}
