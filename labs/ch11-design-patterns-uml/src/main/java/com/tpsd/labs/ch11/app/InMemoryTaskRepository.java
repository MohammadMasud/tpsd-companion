package com.tpsd.labs.ch11.app;

import com.tpsd.labs.ch11.domain.Task;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryTaskRepository implements TaskRepository {

    private final Map<Long, Task> store = new ConcurrentHashMap<>();

    @Override
    public Task save(Task task) {
        long id = task.id().orElseThrow(() -> new IllegalArgumentException("task needs an id before saving"));
        store.put(id, task);
        return task;
    }

    @Override
    public Optional<Task> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Task> findAll() {
        return new ArrayList<>(store.values());
    }
}
