package com.tpsd.taskmanager.task.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.taskmanager.auth.User;
import com.tpsd.taskmanager.auth.UserRepository;
import com.tpsd.taskmanager.support.PostgresTestcontainersConfig;
import com.tpsd.taskmanager.support.TestClocks;
import com.tpsd.taskmanager.task.dto.TaskResponse;
import com.tpsd.taskmanager.task.entity.Task;
import com.tpsd.taskmanager.task.entity.TaskStatus;
import com.tpsd.taskmanager.task.repository.TaskRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.time.Clock;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * NFR-6 guard: listing my tasks must cost one SQL statement, however many tasks or users exist.
 * This catches N+1 selects (for example an EAGER owner association) and in-memory filtering.
 */
@Tag("docker")
@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresTestcontainersConfig.class, TaskService.class, TaskListQueryCountIT.FixedClockConfig.class})
class TaskListQueryCountIT {

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClockConfig {
        @Bean
        Clock clock() {
            return TestClocks.FIXED;
        }
    }

    @Autowired
    private TaskService taskService;
    @Autowired
    private TaskRepository taskRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    @DisplayName("NFR-6: GET /api/tasks issues a single SELECT (no N+1)")
    void listingTasksIssuesOneStatement() {
        User me = null;
        for (int u = 0; u < 5; u++) {
            User user = userRepository.save(new User("user" + u, "hash", TestClocks.NOW));
            if (u == 0) {
                me = user;
            }
            for (int t = 0; t < 10; t++) {
                taskRepository.save(new Task(user, "task " + t, null, TaskStatus.TODO, null, TestClocks.NOW));
            }
        }
        entityManager.flush();
        entityManager.clear();

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        List<TaskResponse> tasks = taskService.list(me.getId(), null, null);

        assertThat(tasks).hasSize(10);
        assertThat(statistics.getPrepareStatementCount())
                .as("SQL statements executed to list one user's tasks")
                .isEqualTo(1);
    }
}
