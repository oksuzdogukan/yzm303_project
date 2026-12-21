package com.localready.criteria;

import com.localready.evaluation.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class CriteriaVersionLifecycleTest {
    private static final Instant NOW = Instant.parse("2026-12-13T10:00:00Z");
    private CriteriaSet set() { return new CriteriaSet(25L, "Suppliers", "", NOW); }
    private RequirementInput input(int days) {
        return new RequirementInput("Safety", "", RuleType.DOCUMENT_VALID,
            RuleParams.of(Map.of("documentTypes", List.of("ISO_45001", "OHSAS_18001"), "minRemainingDays", days)), true, 8);
    }
    @Test void rejectsEmptyPublication() {
        var v = set().versions().getFirst();
        assertThrows(InvalidVersionStateException.class, () -> v.publish(NOW));
        assertEquals(VersionStatus.DRAFT, v.status()); assertNull(v.publishedAt());
    }
    @Test void publishesAndProtectsRequirements() {
        var v = set().versions().getFirst(); var r = v.addRequirement(input(30));
        v.publish(NOW.plusSeconds(1));
        assertEquals(VersionStatus.PUBLISHED, v.status()); assertEquals(NOW.plusSeconds(1), v.publishedAt());
        assertThrows(ImmutableVersionException.class, () -> v.addRequirement(input(5)));
        assertThrows(ImmutableVersionException.class, () -> v.replaceRequirement(1L, input(5)));
        assertThrows(ImmutableVersionException.class, () -> v.removeRequirement(1L));
        assertThrows(ImmutableVersionException.class, () -> r.replace(input(5)));
        assertThrows(ImmutableVersionException.class, () -> v.publish(NOW));
    }
    @Test void copiesLatestWithIndependentRequirements() {
        var set = set(); var v1 = set.versions().getFirst(); var original = v1.addRequirement(input(30));
        v1.publish(NOW); var v2 = set.createDraftFromLatest(NOW.plusSeconds(1));
        assertEquals(2, v2.versionNumber()); assertEquals(VersionStatus.DRAFT, v2.status()); assertNull(v2.publishedAt());
        var copied = v2.requirements().getFirst(); assertNotSame(original, copied); assertNull(copied.id());
        assertEquals(original.displayOrder(), copied.displayOrder()); assertEquals(original.params().asMap(), copied.params().asMap());
        copied.replace(input(60)); assertEquals(30, original.params().requireInt("minRemainingDays"));
        v2.publish(NOW.plusSeconds(2)); var v3 = set.createDraftFromLatest(NOW.plusSeconds(3));
        assertEquals(3, v3.versionNumber()); assertEquals(60, v3.requirements().getFirst().params().requireInt("minRemainingDays"));
    }
    @Test void tc14_addingToTheCopyLeavesTheOriginalUnchanged() {
        var set = set(); var v1 = set.versions().getFirst(); v1.addRequirement(input(30)); v1.publish(NOW);
        var v2 = set.createDraftFromLatest(NOW.plusSeconds(1));
        v2.addRequirement(new RequirementInput("Environment", "", RuleType.DOCUMENT_VALID,
            RuleParams.of(Map.of("documentTypes", List.of("ISO_14001"), "minRemainingDays", 0)), false, 1));
        assertEquals(2, v2.requirements().size()); assertEquals(1, v1.requirements().size());
        assertEquals("Safety", v1.requirements().getFirst().name()); assertEquals(VersionStatus.PUBLISHED, v1.status());
    }
    @Test void rejectsSecondDraft() {
        var set = set(); assertThrows(InvalidVersionStateException.class, () -> set.createDraftFromLatest(NOW));
        var v = set.versions().getFirst(); v.addRequirement(input(30)); v.publish(NOW);
        set.createDraftFromLatest(NOW); assertThrows(InvalidVersionStateException.class, () -> set.createDraftFromLatest(NOW));
    }
    @Test void archivePreservesHistoryAndFreezesDraft() {
        var set = set(); var v = set.versions().getFirst(); v.addRequirement(input(30)); v.publish(NOW);
        var draft = set.createDraftFromLatest(NOW); set.archive(); set.archive();
        assertTrue(set.archived()); assertEquals(2, set.versions().size()); assertEquals(VersionStatus.PUBLISHED, v.status());
        assertEquals(30, v.requirements().getFirst().params().requireInt("minRemainingDays"));
        assertThrows(InvalidVersionStateException.class, () -> draft.addRequirement(input(5)));
        assertThrows(InvalidVersionStateException.class, () -> draft.publish(NOW));
        assertThrows(InvalidVersionStateException.class, () -> set.createDraftFromLatest(NOW));
    }
    @Test void rejectsPublicationBeforeCreation() {
        var v = set().versions().getFirst(); v.addRequirement(input(30));
        assertThrows(InvalidVersionStateException.class, () -> v.publish(NOW.minusSeconds(1)));
    }
}
