package com.tpsd.labs.ch11.singleton;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Singleton: and why to be careful")
class SingletonTest {

    @Test
    void thereIsExactlyOneInstance() {
        assertThat(IdSequence.valueOf("INSTANCE")).isSameAs(IdSequence.INSTANCE);
        assertThat(BookStyleSingleton.getInstance()).isSameAs(BookStyleSingleton.getInstance());
    }

    @Test
    void enumSingletonHandsOutUniqueIdsUnderConcurrency() throws InterruptedException {
        Set<Long> seen = ConcurrentHashMap.newKeySet();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 1_000; i++) {
                pool.submit(() -> seen.add(IdSequence.INSTANCE.nextId()));
            }
            pool.shutdown();
            assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
        assertThat(seen).hasSize(1_000);
    }

    @Test
    void globalStateLeaksBetweenTests() {
        // We cannot assert that the next id is 1: other tests (in any order) already used
        // the shared instance. This is the testability cost of a singleton.
        assertThat(IdSequence.INSTANCE.nextId()).isPositive();
    }

    @Test
    void dependingOnTheInterfaceMakesTestsPredictable() {
        AtomicLong counter = new AtomicLong(41);
        IdGenerator fake = counter::incrementAndGet;
        assertThat(fake.nextId()).isEqualTo(42);
        assertThat(fake.nextId()).isEqualTo(43);
    }
}
