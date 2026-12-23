package com.tpsd.taskmanager.task.service;

import com.tpsd.taskmanager.auth.User;
import com.tpsd.taskmanager.auth.UserRepository;
import com.tpsd.taskmanager.common.error.ResourceNotFoundException;
import com.tpsd.taskmanager.task.dto.TaskRequest;
import com.tpsd.taskmanager.task.dto.TaskResponse;
import com.tpsd.taskmanager.task.dto.TaskSummaryResponse;
import com.tpsd.taskmanager.task.entity.Task;
import com.tpsd.taskmanager.task.entity.TaskStatus;
import com.tpsd.taskmanager.task.repository.StatusCount;
import com.tpsd.taskmanager.task.repository.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for tasks (FR-3 to FR-7). Every method takes the caller's user id and every lookup is
 * scoped by it, so a task that belongs to someone else behaves exactly like a task that does not exist.
 */
@Service
@Transactional(readOnly = true)
public class TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public TaskService(TaskRepository taskRepository, UserRepository userRepository, Clock clock) {
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    public List<TaskResponse> list(Long userId, TaskStatus status, String sort) {
        Sort order = TaskSort.parse(sort);
        List<Task> tasks = status == null
                ? taskRepository.findAllByUserId(userId, order)
                : taskRepository.findAllByUserIdAndStatus(userId, status, order);
        LocalDate today = today();
        return tasks.stream().map(task -> TaskResponse.from(task, today)).toList();
    }

    public TaskResponse get(Long userId, Long taskId) {
        return TaskResponse.from(findOwnedTask(userId, taskId), today());
    }

    @Transactional
    public TaskResponse create(Long userId, TaskRequest request) {
        // A reference avoids a SELECT on users: we only need the foreign key.
        User owner = userRepository.getReferenceById(userId);
        Task task = new Task(owner, request.title(), request.description(), request.status(), request.dueDate(),
                now());
        Task saved = taskRepository.save(task);
        log.info("Created task id={} for user id={}", saved.getId(), userId);
        return TaskResponse.from(saved, today());
    }

    @Transactional
    public TaskResponse update(Long userId, Long taskId, TaskRequest request) {
        Task task = findOwnedTask(userId, taskId);
        task.update(request.title(), request.description(), request.status(), request.dueDate(), now());
        return TaskResponse.from(task, today());
    }

    @Transactional
    public void delete(Long userId, Long taskId) {
        Task task = findOwnedTask(userId, taskId);
        taskRepository.delete(task);
        log.info("Deleted task id={} for user id={}", taskId, userId);
    }

    public TaskSummaryResponse summary(Long userId) {
        Map<TaskStatus, Long> counts = new EnumMap<>(TaskStatus.class);
        for (StatusCount row : taskRepository.countByStatus(userId)) {
            counts.put(row.status(), row.count());
        }
        long overdue = taskRepository.countOverdue(userId, today());
        return new TaskSummaryResponse(
                counts.getOrDefault(TaskStatus.TODO, 0L),
                counts.getOrDefault(TaskStatus.IN_PROGRESS, 0L),
                counts.getOrDefault(TaskStatus.DONE, 0L),
                overdue);
    }

    /** FR-6: another user's task is reported as "not found" so its existence is not revealed. */
    private Task findOwnedTask(Long userId, Long taskId) {
        return taskRepository.findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Task %d not found".formatted(taskId)));
    }

    /** "Today" in the application's configured time zone (see {@code app.timezone}). */
    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private Instant now() {
        return clock.instant();
    }
}
