package com.tpsd.labs.ch11.singleton;

/** What the rest of the code depends on: an interface, not the singleton itself. */
@FunctionalInterface
public interface IdGenerator {

    long nextId();
}
