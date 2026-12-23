package com.tpsd.taskmanager.support;

import com.tpsd.taskmanager.auth.User;
import com.tpsd.taskmanager.task.entity.Task;
import com.tpsd.taskmanager.task.entity.TaskStatus;
import java.time.LocalDate;
import org.springframework.test.util.ReflectionTestUtils;

/** Builders for entities in unit tests, where there is no database to assign ids. */
public final class TestData {

    private TestData() {
    }

    public static User user(long id, String username) {
        User user = new User(username, "$2a$10$hash", TestClocks.NOW);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static Task task(long id, User owner, String title, TaskStatus status, LocalDate dueDate) {
        Task task = new Task(owner, title, null, status, dueDate, TestClocks.NOW);
        ReflectionTestUtils.setField(task, "id", id);
        return task;
    }
}
