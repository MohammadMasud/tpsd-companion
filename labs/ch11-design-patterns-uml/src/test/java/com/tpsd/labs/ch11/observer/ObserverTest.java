package com.tpsd.labs.ch11.observer;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.labs.ch11.decorator.InMemoryNotifier;
import com.tpsd.labs.ch11.domain.TaskStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Observer: task status notifications")
class ObserverTest {

    private final TaskEventPublisher publisher = new TaskEventPublisher();

    @Test
    void everySubscriberIsNotified() {
        AuditTrailListener audit = new AuditTrailListener();
        InMemoryNotifier inbox = new InMemoryNotifier();
        publisher.subscribe(audit);
        publisher.subscribe(new CompletionNotifier(inbox, "sam"));

        publisher.publish(new TaskEvent.TaskCreated(1, "Fix login"));
        publisher.publish(new TaskEvent.TaskStatusChanged(1, "Fix login", TaskStatus.TODO, TaskStatus.IN_PROGRESS));
        publisher.publish(new TaskEvent.TaskStatusChanged(1, "Fix login", TaskStatus.IN_PROGRESS, TaskStatus.DONE));

        assertThat(audit.entries()).containsExactly(
                "#1 created: Fix login", "#1 TODO -> IN_PROGRESS", "#1 IN_PROGRESS -> DONE");
        assertThat(inbox.sent()).containsExactly("sam: Task #1 'Fix login' is done");
    }

    @Test
    void unsubscribedListenersHearNothing() {
        AuditTrailListener audit = new AuditTrailListener();
        publisher.subscribe(audit);
        publisher.unsubscribe(audit);
        publisher.publish(new TaskEvent.TaskCreated(1, "x"));
        assertThat(audit.entries()).isEmpty();
    }

    @Test
    void aFailingListenerDoesNotStopTheOthers() {
        AuditTrailListener audit = new AuditTrailListener();
        publisher.subscribe(event -> {
            throw new IllegalStateException("mail server down");
        });
        publisher.subscribe(audit);

        publisher.publish(new TaskEvent.TaskCreated(2, "Deploy"));

        assertThat(audit.entries()).containsExactly("#2 created: Deploy");
        assertThat(publisher.failures()).singleElement().asString().contains("mail server down");
    }
}
