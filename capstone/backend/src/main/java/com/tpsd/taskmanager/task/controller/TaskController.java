package com.tpsd.taskmanager.task.controller;

import com.tpsd.taskmanager.security.UserPrincipal;
import com.tpsd.taskmanager.task.dto.TaskRequest;
import com.tpsd.taskmanager.task.dto.TaskResponse;
import com.tpsd.taskmanager.task.dto.TaskSummaryResponse;
import com.tpsd.taskmanager.task.entity.TaskStatus;
import com.tpsd.taskmanager.task.service.TaskService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin HTTP adapter over {@link TaskService}: it extracts the authenticated user, validates input and
 * maps results to status codes. It holds no business rules.
 */
@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /** US-4: {@code GET /api/tasks?status=TODO&sort=dueDate,asc}. */
    @GetMapping
    public List<TaskResponse> list(@AuthenticationPrincipal UserPrincipal user,
                                   @RequestParam(required = false) TaskStatus status,
                                   @RequestParam(required = false) String sort) {
        return taskService.list(user.getId(), status, sort);
    }

    /** US-6: counts by status plus overdue. */
    @GetMapping("/summary")
    public TaskSummaryResponse summary(@AuthenticationPrincipal UserPrincipal user) {
        return taskService.summary(user.getId());
    }

    @GetMapping("/{id}")
    public TaskResponse get(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        return taskService.get(user.getId(), id);
    }

    /** US-3: 201 with a {@code Location} header pointing at the new task. */
    @PostMapping
    public ResponseEntity<TaskResponse> create(@AuthenticationPrincipal UserPrincipal user,
                                               @Valid @RequestBody TaskRequest request) {
        TaskResponse created = taskService.create(user.getId(), request);
        // Relative reference (RFC 9110 allows it): correct behind any proxy or host name.
        URI location = URI.create("/api/tasks/" + created.id());
        return ResponseEntity.created(location).body(created);
    }

    /** US-5: full replacement of the editable fields. */
    @PutMapping("/{id}")
    public TaskResponse update(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id,
                               @Valid @RequestBody TaskRequest request) {
        return taskService.update(user.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        taskService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
