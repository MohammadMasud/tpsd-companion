package com.tpsd.labs.ch11.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tpsd.labs.ch11.decorator.InMemoryNotifier;
import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import com.tpsd.labs.ch11.domain.TaskStatus;
import com.tpsd.labs.ch11.factory.TaskFactory;
import com.tpsd.labs.ch11.factory.TaskType;
import com.tpsd.labs.ch11.observer.AuditTrailListener;
import com.tpsd.labs.ch11.observer.CompletionNotifier;
import com.tpsd.labs.ch11.observer.TaskEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.NoSuchElementException;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The scenario from uml/task-creation-sequence.puml, end to end. */
@DisplayName("Patterns working together: TaskService")
class TaskServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-03-10T09:00:00Z"), ZoneOffset.UTC);
    private final InMemoryTaskRepository repository = new InMemoryTaskRepository();
    private final TaskEventPublisher events = new TaskEventPublisher();
    private final AuditTrailListener audit = new AuditTrailListener();
    private final InMemoryNotifier inbox = new InMemoryNotifier();
    private TaskService service;

    @BeforeEach
    void setUp() {
        AtomicLong ids = new AtomicLong();
        events.subscribe(audit);
        events.subscribe(new CompletionNotifier(inbox, "owner"));
        service = new TaskService(new TaskFactory(), ids::incrementAndGet, repository, events, clock);
    }

    @Test
    void createUsesFactoryAssignsIdSavesAndPublishes() {
        Task bug = service.create(TaskType.BUG, "Login fails");

        assertThat(bug.id()).contains(1L);
        assertThat(bug.priority()).isEqualTo(Priority.HIGH);
        assertThat(bug.dueDate()).contains(LocalDate.of(2026, 3, 12));
        assertThat(repository.findById(1)).contains(bug);
        assertThat(audit.entries()).containsExactly("#1 created: Login fails");
    }

    @Test
    void changeStatusFollowsTheStateMachineAndNotifiesObservers() {
        service.create(TaskType.CHORE, "Rotate keys");

        service.changeStatus(1, TaskStatus.IN_PROGRESS);
        service.changeStatus(1, TaskStatus.DONE);

        assertThat(repository.findById(1).orElseThrow().status()).isEqualTo(TaskStatus.DONE);
        assertThat(audit.entries()).containsExactly(
                "#1 created: Rotate keys", "#1 TODO -> IN_PROGRESS", "#1 IN_PROGRESS -> DONE");
        assertThat(inbox.sent()).containsExactly("owner: Task #1 'Rotate keys' is done");
    }

    @Test
    void forbiddenTransitionChangesNothingAndPublishesNothing() {
        service.create(TaskType.CHORE, "Rotate keys");
        service.changeStatus(1, TaskStatus.DONE);

        assertThatIllegalStateException().isThrownBy(() -> service.changeStatus(1, TaskStatus.TODO));
        assertThat(audit.entries()).hasSize(2);
    }

    @Test
    void unknownTaskIsReported() {
        assertThatThrownBy(() -> service.changeStatus(99, TaskStatus.DONE)).isInstanceOf(NoSuchElementException.class);
    }
}
