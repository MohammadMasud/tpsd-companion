package com.tpsd.labs.ch11.decorator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Decorator: notifiers")
class DecoratorTest {

    /** Fails a given number of times, then delegates. */
    private static final class FlakyNotifier implements Notifier {
        private final Notifier inner;
        private int failuresLeft;
        private int calls;

        FlakyNotifier(Notifier inner, int failures) {
            this.inner = inner;
            this.failuresLeft = failures;
        }

        @Override
        public void send(String recipient, String message) {
            calls++;
            if (failuresLeft-- > 0) {
                throw new IllegalStateException("timeout");
            }
            inner.send(recipient, message);
        }
    }

    @Test
    void retryingNotifierRetriesUntilItSucceeds() {
        InMemoryNotifier inbox = new InMemoryNotifier();
        FlakyNotifier flaky = new FlakyNotifier(inbox, 2);

        new RetryingNotifier(flaky, 3).send("sam", "hello");

        assertThat(flaky.calls).isEqualTo(3);
        assertThat(inbox.sent()).containsExactly("sam: hello");
    }

    @Test
    void retryingNotifierGivesUpAfterMaxAttempts() {
        FlakyNotifier flaky = new FlakyNotifier(new InMemoryNotifier(), 5);
        assertThatThrownBy(() -> new RetryingNotifier(flaky, 3).send("sam", "hello")).hasMessage("timeout");
        assertThat(flaky.calls).isEqualTo(3);
    }

    @Test
    void decoratorsStack() {
        InMemoryNotifier inbox = new InMemoryNotifier();
        Notifier notifier = new RetryingNotifier(new RedactingNotifier(new FlakyNotifier(inbox, 1)), 2);

        notifier.send("ops", "Reset requested by jane.doe@example.com");

        assertThat(inbox.sent()).containsExactly("ops: Reset requested by [redacted]");
    }
}
