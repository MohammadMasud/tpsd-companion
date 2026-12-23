package com.tpsd.taskmanager.task.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tpsd.taskmanager.auth.User;
import com.tpsd.taskmanager.auth.UserRepository;
import com.tpsd.taskmanager.common.error.ResourceNotFoundException;
import com.tpsd.taskmanager.support.TestClocks;
import com.tpsd.taskmanager.support.TestData;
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
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    private static final long ALICE_ID = 1L;
    private static final long BOB_ID = 2L;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    private TaskService taskService;
    private User alice;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository, userRepository, TestClocks.FIXED);
        alice = TestData.user(ALICE_ID, "alice");
    }

    @Nested
    class Create {

        @Test
        @DisplayName("FR-3: status defaults to TODO and timestamps come from the clock")
        void createsTaskWithDefaults() {
            when(userRepository.getReferenceById(ALICE_ID)).thenReturn(alice);
            when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

            TaskResponse response = taskService.create(ALICE_ID,
                    new TaskRequest("Write tests", "with Mockito", null, null));

            ArgumentCaptor<Task> saved = ArgumentCaptor.forClass(Task.class);
            verify(taskRepository).save(saved.capture());
            assertThat(saved.getValue().getUser()).isSameAs(alice);
            assertThat(response.title()).isEqualTo("Write tests");
            assertThat(response.status()).isEqualTo(TaskStatus.TODO);
            assertThat(response.createdAt()).isEqualTo(TestClocks.NOW);
            assertThat(response.updatedAt()).isEqualTo(TestClocks.NOW);
            assertThat(response.overdue()).isFalse();
        }
    }

    @Nested
    class Listing {

        @Test
        @DisplayName("FR-4: without a status filter, lists all of my tasks with the default sort")
        void listsAllWithDefaultSort() {
            when(taskRepository.findAllByUserId(ALICE_ID, TaskSort.DEFAULT))
                    .thenReturn(List.of(TestData.task(10L, alice, "a", TaskStatus.TODO, null)));

            List<TaskResponse> result = taskService.list(ALICE_ID, null, null);

            assertThat(result).extracting(TaskResponse::id).containsExactly(10L);
        }

        @Test
        @DisplayName("FR-4: the status filter and sort are passed to the repository, scoped by my user id")
        void filtersByStatusAndSorts() {
            Sort expectedSort = TaskSort.parse("dueDate,asc");
            when(taskRepository.findAllByUserIdAndStatus(ALICE_ID, TaskStatus.TODO, expectedSort))
                    .thenReturn(List.of());

            taskService.list(ALICE_ID, TaskStatus.TODO, "dueDate,asc");

            verify(taskRepository).findAllByUserIdAndStatus(ALICE_ID, TaskStatus.TODO, expectedSort);
            verify(taskRepository, never()).findAllByUserId(any(), any());
        }

        @Test
        @DisplayName("FR-7: overdue is computed for each task relative to today")
        void computesOverdue() {
            when(taskRepository.findAllByUserId(eq(ALICE_ID), any(Sort.class))).thenReturn(List.of(
                    TestData.task(1L, alice, "late", TaskStatus.TODO, TestClocks.TODAY.minusDays(1)),
                    TestData.task(2L, alice, "today", TaskStatus.TODO, TestClocks.TODAY),
                    TestData.task(3L, alice, "done", TaskStatus.DONE, TestClocks.TODAY.minusDays(1))));

            List<TaskResponse> result = taskService.list(ALICE_ID, null, null);

            assertThat(result).extracting(TaskResponse::overdue).containsExactly(true, false, false);
        }
    }

    @Nested
    class Ownership {

        @Test
        @DisplayName("FR-5: I can read my own task")
        void getsOwnTask() {
            when(taskRepository.findByIdAndUserId(10L, ALICE_ID))
                    .thenReturn(Optional.of(TestData.task(10L, alice, "mine", TaskStatus.TODO, null)));

            assertThat(taskService.get(ALICE_ID, 10L).title()).isEqualTo("mine");
        }

        @Test
        @DisplayName("FR-6: another user's task is reported as not found")
        void otherUsersTaskIsNotFound() {
            when(taskRepository.findByIdAndUserId(10L, BOB_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> taskService.get(BOB_ID, 10L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Task 10 not found");
        }

        @Test
        @DisplayName("FR-6: another user cannot update my task")
        void otherUserCannotUpdate() {
            when(taskRepository.findByIdAndUserId(10L, BOB_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> taskService.update(BOB_ID, 10L, new TaskRequest("x", null, null, null)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("FR-6: another user cannot delete my task")
        void otherUserCannotDelete() {
            when(taskRepository.findByIdAndUserId(10L, BOB_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> taskService.delete(BOB_ID, 10L))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(taskRepository, never()).delete(any());
        }
    }

    @Nested
    class UpdateAndDelete {

        @Test
        @DisplayName("US-5: PUT replaces every editable field")
        void updateReplacesFields() {
            Task task = TestData.task(10L, alice, "old", TaskStatus.TODO, null);
            when(taskRepository.findByIdAndUserId(10L, ALICE_ID)).thenReturn(Optional.of(task));
            LocalDate due = LocalDate.of(2026, 4, 1);

            TaskResponse response = taskService.update(ALICE_ID, 10L,
                    new TaskRequest("new", "details", TaskStatus.IN_PROGRESS, due));

            assertThat(response.title()).isEqualTo("new");
            assertThat(response.description()).isEqualTo("details");
            assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
            assertThat(response.dueDate()).isEqualTo(due);
        }

        @Test
        void deleteRemovesOwnTask() {
            Task task = TestData.task(10L, alice, "bye", TaskStatus.TODO, null);
            when(taskRepository.findByIdAndUserId(10L, ALICE_ID)).thenReturn(Optional.of(task));

            taskService.delete(ALICE_ID, 10L);

            verify(taskRepository).delete(task);
        }
    }

    @Nested
    class Summary {

        @Test
        @DisplayName("US-6: counts by status, with zero for missing statuses, plus overdue")
        void summarizes() {
            when(taskRepository.countByStatus(ALICE_ID)).thenReturn(List.of(
                    new StatusCount(TaskStatus.TODO, 3), new StatusCount(TaskStatus.DONE, 2)));
            when(taskRepository.countOverdue(ALICE_ID, TestClocks.TODAY)).thenReturn(1L);

            TaskSummaryResponse summary = taskService.summary(ALICE_ID);

            assertThat(summary).isEqualTo(new TaskSummaryResponse(3, 0, 2, 1));
        }
    }

    @Nested
    class TimeZones {

        /**
         * 02:00 UTC on 10 March is still 9 March in New York. With app.timezone=America/New_York,
         * "today" is the 9th, so a task due on the 9th is due today and must not be overdue.
         */
        @Test
        @DisplayName("FR-7: 'today' is evaluated in the configured time zone, not in UTC")
        void overdueUsesConfiguredTimeZone() {
            Clock newYork = Clock.fixed(Instant.parse("2026-03-10T02:00:00Z"), ZoneId.of("America/New_York"));
            TaskService service = new TaskService(taskRepository, userRepository, newYork);
            LocalDate march9 = LocalDate.of(2026, 3, 9);
            when(taskRepository.findAllByUserId(eq(ALICE_ID), any(Sort.class)))
                    .thenReturn(List.of(TestData.task(1L, alice, "due today in NY", TaskStatus.TODO, march9)));
            when(taskRepository.countByStatus(ALICE_ID)).thenReturn(List.of());

            assertThat(service.list(ALICE_ID, null, null)).singleElement()
                    .extracting(TaskResponse::overdue).isEqualTo(false);

            service.summary(ALICE_ID);
            verify(taskRepository).countOverdue(ALICE_ID, march9);
        }
    }
}
