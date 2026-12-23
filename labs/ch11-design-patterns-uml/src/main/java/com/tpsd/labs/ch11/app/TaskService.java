package com.tpsd.labs.ch11.app;

import com.tpsd.labs.ch11.domain.Task;
import com.tpsd.labs.ch11.domain.TaskStatus;
import com.tpsd.labs.ch11.factory.TaskFactory;
import com.tpsd.labs.ch11.factory.TaskType;
import com.tpsd.labs.ch11.observer.TaskEvent;
import com.tpsd.labs.ch11.observer.TaskEventPublisher;
import com.tpsd.labs.ch11.singleton.IdGenerator;
import java.time.Clock;
import java.time.LocalDate;
import java.util.NoSuchElementException;

/**
 * Application service that wires the patterns together. Its {@link #create} method is
 * the scenario drawn in {@code uml/task-creation-sequence.puml}.
 *
 * <p>Every collaborator is passed into the constructor (dependency injection). That is why
 * the tests can use a fixed clock and a predictable id generator, instead of
 * {@code LocalDate.now()} and the global {@code IdSequence.INSTANCE}.
 */
public final class TaskService {

    private final TaskFactory factory;
    private final IdGenerator ids;
    private final TaskRepository repository;
    private final TaskEventPublisher events;
    private final Clock clock;

    public TaskService(TaskFactory factory, IdGenerator ids, TaskRepository repository,
                       TaskEventPublisher events, Clock clock) {
        this.factory = factory;
        this.ids = ids;
        this.repository = repository;
        this.events = events;
        this.clock = clock;
    }

    public Task create(TaskType type, String title) {
        Task draft = factory.create(type, title, LocalDate.now(clock));
        Task saved = repository.save(draft.withId(ids.nextId()));
        long id = saved.id().orElseThrow();
        events.publish(new TaskEvent.TaskCreated(id, saved.title()));
        return saved;
    }

    public Task changeStatus(long id, TaskStatus next) {
        Task current = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Task " + id + " not found"));
        Task updated = repository.save(current.transitionTo(next));
        events.publish(new TaskEvent.TaskStatusChanged(id, updated.title(), current.status(), next));
        return updated;
    }
}
