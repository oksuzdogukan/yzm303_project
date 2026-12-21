package com.localready.evaluation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class RuleCatalogTest {

    @Test
    @DisplayName("TC-07 - Unknown rule type is rejected")
    void rejectsNullType() {
        assertThrows(
                UnknownRuleTypeException.class,
                () -> RuleCatalog.getInstance().creatorFor(null)
        );
    }

    @Test
    @DisplayName("TC-08 - Singleton returns the same instance across 100 threads")
    void sameInstanceFromParallelThreads() throws Exception {
        int threadCount = 100;

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<RuleCatalog>> results = new ArrayList<>();

        try {
            for (int i = 0; i < threadCount; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();

                    return RuleCatalog.getInstance();
                }));
            }

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "All 100 threads must be ready"
            );

            start.countDown();

            RuleCatalog expected =
                    results.get(0).get(10, TimeUnit.SECONDS);

            for (Future<RuleCatalog> result : results) {
                assertSame(
                        expected,
                        result.get(10, TimeUnit.SECONDS)
                );
            }

            assertSame(expected, RuleCatalog.getInstance());

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    @DisplayName("TC-09 - RuleCatalog registry is immutable")
    void registryIsImmutable() {
        RuleCatalog catalog = RuleCatalog.getInstance();

        assertThrows(
                UnsupportedOperationException.class,
                () -> catalog.supportedTypes()
                        .add(RuleType.MANUAL_CHECK)
        );
    }

    @Test
    void registersAllAgreedTypes() {
        RuleCatalog catalog = RuleCatalog.getInstance();

        assertEquals(
                EnumSet.allOf(RuleType.class),
                catalog.supportedTypes()
        );

        for (RuleType type : RuleType.values()) {
            var creator = catalog.creatorFor(type);

            assertNotNull(creator);
            assertEquals(type, creator.type());
            assertSame(creator, catalog.creatorFor(type));
        }
    }
}
