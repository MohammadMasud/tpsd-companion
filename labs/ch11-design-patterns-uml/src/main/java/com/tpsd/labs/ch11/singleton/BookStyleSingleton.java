package com.tpsd.labs.ch11.singleton;

/**
 * The classic lazy singleton as shown in Chapter 11. It is correct in a single thread.
 * Under concurrency, two threads can both see {@code instance == null} and create two
 * objects. Fixes: an enum ({@link IdSequence}), eager initialisation, or the
 * initialization-on-demand holder idiom. Kept here for comparison; do not copy it.
 */
public final class BookStyleSingleton {

    private static BookStyleSingleton instance = null;

    private BookStyleSingleton() {
    }

    public static BookStyleSingleton getInstance() {
        if (instance == null) {
            instance = new BookStyleSingleton();
        }
        return instance;
    }
}
