package com.localready.evaluation;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class RuleCatalogTest {
    @Test void singletonIdentity() {
        assertSame(RuleCatalog.getInstance(), RuleCatalog.getInstance());
    }
    @Test void registersAllAgreedTypes() {
        var catalog = RuleCatalog.getInstance();
        assertEquals(Set.of(RuleType.DOCUMENT_VALID, RuleType.MIN_EXPERIENCE_YEARS,
            RuleType.MANUAL_CHECK), catalog.supportedTypes());
        for (var type : catalog.supportedTypes()) {
            assertEquals(type, catalog.creatorFor(type).type());
            assertSame(catalog.creatorFor(type), catalog.creatorFor(type));
        }
    }
    @Test void registryIsImmutable() {
        assertThrows(UnsupportedOperationException.class,
            () -> RuleCatalog.getInstance().supportedTypes().clear());
    }
    @Test void rejectsNullType() {
        assertThrows(UnknownRuleTypeException.class, () -> RuleCatalog.getInstance().creatorFor(null));
    }
}
