package com.localready.criteria;

import com.localready.evaluation.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CriteriaVersionProviderTest {
    private final CriteriaVersionRepository repository = mock(CriteriaVersionRepository.class);
    private final CriteriaVersionProviderImpl provider = new CriteriaVersionProviderImpl(repository);
    private final Instant now = Instant.parse("2026-12-13T10:00:00Z");

    @Test void historicalArchivedVersionIsReadable() {
        var set = new CriteriaSet(25L, "Suppliers", "", now);
        var v = set.versions().get(0);
        v.addRequirement(new RequirementInput("Experience", "", RuleType.MIN_EXPERIENCE_YEARS,
            RuleParams.of(Map.of("years", 5)), true, 8));
        v.publish(now);
        set.createDraftFromLatest(now);
        set.archive();
        when(repository.findById(101L)).thenReturn(Optional.of(v));
        when(repository.ownerOf(101L)).thenReturn(Optional.of(25L));
        assertEquals(5, provider.requirementsOf(101L).get(0).params().requireInt("years"));
        assertEquals(25L, provider.ownerOrganizationOf(101L));
    }
    @Test void draftOwnerReadableButRequirementsRejected() {
        var set = new CriteriaSet(25L, "Suppliers", "", now);
        when(repository.findById(103L)).thenReturn(Optional.of(set.versions().get(0)));
        when(repository.ownerOf(103L)).thenReturn(Optional.of(25L));
        when(repository.availableForApplication(103L)).thenReturn(Optional.of(false));
        assertEquals(25L, provider.ownerOrganizationOf(103L));
        assertFalse(provider.isAvailableForNewApplication(103L));
        assertThrows(IllegalArgumentException.class, () -> provider.requirementsOf(103L));
    }
    @Test void labelIsSetNameAndVersionNumberNotTheId() {
        var set = new CriteriaSet(25L, "Suppliers", "", now);
        var v1 = set.versions().get(0);
        v1.addRequirement(new RequirementInput("Experience", "", RuleType.MIN_EXPERIENCE_YEARS,
            RuleParams.of(Map.of("years", 5)), true, 8));
        v1.publish(now);
        var v2 = set.createDraftFromLatest(now);
        when(repository.findById(3L)).thenReturn(Optional.of(v2));   // id 3 is the set's second version
        var label = provider.labelOf(3L);
        assertEquals("Suppliers", label.setName());
        assertEquals(2, label.versionNumber());
    }
    @Test void unknownVersionRejectedByAllMethods() {
        assertThrows(IllegalArgumentException.class, () -> provider.requirementsOf(999L));
        assertThrows(IllegalArgumentException.class, () -> provider.ownerOrganizationOf(999L));
        assertThrows(IllegalArgumentException.class, () -> provider.isAvailableForNewApplication(999L));
        assertThrows(IllegalArgumentException.class, () -> provider.labelOf(999L));
    }
    @Test void eligibilityDelegatesToDatabase() {
        when(repository.availableForApplication(102L)).thenReturn(Optional.of(true));
        when(repository.availableForApplication(101L)).thenReturn(Optional.of(false));
        assertTrue(provider.isAvailableForNewApplication(102L));
        assertFalse(provider.isAvailableForNewApplication(101L));
    }
}
