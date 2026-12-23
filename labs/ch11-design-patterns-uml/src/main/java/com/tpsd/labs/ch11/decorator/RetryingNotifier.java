package com.tpsd.labs.ch11.decorator;

/**
 * DECORATOR: wraps any Notifier and adds retries, without changing it or subclassing it.
 * Decorators stack: {@code new RetryingNotifier(new RedactingNotifier(email), 3)}.
 */
public final class RetryingNotifier implements Notifier {

    private final Notifier inner;
    private final int maxAttempts;

    public RetryingNotifier(Notifier inner, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1");
        }
        this.inner = inner;
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void send(String recipient, String message) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                inner.send(recipient, message);
                return;
            } catch (RuntimeException e) {
                last = e;
            }
        }
        throw last;
    }
}
