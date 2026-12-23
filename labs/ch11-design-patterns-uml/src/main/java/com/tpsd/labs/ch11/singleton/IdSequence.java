package com.tpsd.labs.ch11.singleton;

import java.util.concurrent.atomic.AtomicLong;

/**
 * SINGLETON, the safe way in Java: an enum with one constant. The JVM guarantees exactly
 * one instance, lazy and thread-safe initialisation, and no second copy through
 * serialisation or reflection.
 *
 * <p>Be careful with singletons. They are global mutable state in disguise:
 * <ul>
 *   <li>Tests share the same instance, so test order can change results.</li>
 *   <li>Code that calls {@code IdSequence.INSTANCE} directly hides a dependency and can't
 *       be given a fake in a test.</li>
 *   <li>"Exactly one" is only true per JVM (per class loader). With three replicas of
 *       the service you have three sequences, and duplicate ids.</li>
 * </ul>
 * Prefer to depend on {@link IdGenerator} and pass {@code IdSequence.INSTANCE} in at one
 * place (the composition root). In the capstone, Spring beans are singletons managed by
 * the container, and the database generates ids.
 */
public enum IdSequence implements IdGenerator {
    INSTANCE;

    private final AtomicLong counter = new AtomicLong();

    @Override
    public long nextId() {
        return counter.incrementAndGet();
    }
}
