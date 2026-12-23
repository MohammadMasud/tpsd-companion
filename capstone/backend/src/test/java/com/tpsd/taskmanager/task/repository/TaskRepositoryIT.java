package com.tpsd.taskmanager.task.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.taskmanager.auth.User;
import com.tpsd.taskmanager.auth.UserRepository;
import com.tpsd.taskmanager.support.PostgresTestcontainersConfig;
import com.tpsd.taskmanager.support.TestClocks;
import com.tpsd.taskmanager.task.entity.Task;
import com.tpsd.taskmanager.task.entity.TaskStatus;
import com.tpsd.taskmanager.task.service.TaskSort;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Repository tests against a real PostgreSQL (Testcontainers), with the schema created by Flyway.
 * Requires Docker. Skip with {@code -DexcludedGroups=docker}.
 */
@Tag("docker")
@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestcontainersConfig.class)
class TaskRepositoryIT {

    private static final LocalDate TODAY = TestClocks.TODAY;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        alice = userRepository.save(new User("alice", "hash", TestClocks.NOW));
        bob = userRepository.save(new User("bob", "hash", TestClocks.NOW));
    }

    private Task save(User owner, String title, TaskStatus status, LocalDate dueDate) {
        return taskRepository.save(new Task(owner, title, null, status, dueDate, TestClocks.NOW));
    }

    @Test
    @DisplayName("FR-6: findByIdAndUserId never returns another user's task")
    void findByIdIsScopedByOwner() {
        Task alicesTask = save(alice, "alice's", TaskStatus.TODO, null);

        assertThat(taskRepository.findByIdAndUserId(alicesTask.getId(), alice.getId())).isPresent();
        assertThat(taskRepository.findByIdAndUserId(alicesTask.getId(), bob.getId())).isEmpty();
    }

    @Test
    @DisplayName("FR-4: filter by status and sort by due date ascending, tasks without a due date last")
    void filtersAndSortsByDueDate() {
        save(alice, "no date", TaskStatus.TODO, null);
        save(alice, "later", TaskStatus.TODO, TODAY.plusDays(5));
        save(alice, "sooner", TaskStatus.TODO, TODAY.plusDays(1));
        save(alice, "done", TaskStatus.DONE, TODAY);
        save(bob, "bob's", TaskStatus.TODO, TODAY);

        List<Task> result = taskRepository.findAllByUserIdAndStatus(alice.getId(), TaskStatus.TODO,
                TaskSort.parse("dueDate,asc"));

        assertThat(result).extracting(Task::getTitle).containsExactly("sooner", "later", "no date");
    }

    @Test
    @DisplayName("US-6: counts by status and overdue are computed per user in the database")
    void countsByStatusAndOverdue() {
        save(alice, "late", TaskStatus.TODO, TODAY.minusDays(1));
        save(alice, "late but in progress", TaskStatus.IN_PROGRESS, TODAY.minusDays(3));
        save(alice, "due today", TaskStatus.TODO, TODAY);
        save(alice, "late but done", TaskStatus.DONE, TODAY.minusDays(1));
        save(bob, "bob late", TaskStatus.TODO, TODAY.minusDays(1));

        assertThat(taskRepository.countByStatus(alice.getId())).containsExactlyInAnyOrder(
                new StatusCount(TaskStatus.TODO, 2),
                new StatusCount(TaskStatus.IN_PROGRESS, 1),
                new StatusCount(TaskStatus.DONE, 1));
        assertThat(taskRepository.countOverdue(alice.getId(), TODAY)).isEqualTo(2);
    }

    @Test
    @DisplayName("NFR-6: the indexes from the spec's data model exist")
    void specIndexesExist() {
        List<String> indexes = jdbcTemplate.queryForList(
                "select indexdef from pg_indexes where tablename = 'tasks'", String.class);

        assertThat(indexes).anySatisfy(def -> assertThat(def).contains("(user_id, status)"));
        assertThat(indexes).anySatisfy(def -> assertThat(def).contains("(user_id, due_date)"));
    }
}
