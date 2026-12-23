package com.tpsd.taskmanager.task.repository;

import com.tpsd.taskmanager.task.entity.Task;
import com.tpsd.taskmanager.task.entity.TaskStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Every query here is scoped by {@code userId}. That is how FR-6 (no access to other users' tasks)
 * is enforced: there is intentionally no "find any task by id" method used by the service layer.
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findAllByUserId(Long userId, Sort sort);

    List<Task> findAllByUserIdAndStatus(Long userId, TaskStatus status, Sort sort);

    Optional<Task> findByIdAndUserId(Long id, Long userId);

    @Query("""
            select new com.tpsd.taskmanager.task.repository.StatusCount(t.status, count(t))
            from Task t
            where t.user.id = :userId
            group by t.status
            """)
    List<StatusCount> countByStatus(@Param("userId") Long userId);

    @Query("""
            select count(t)
            from Task t
            where t.user.id = :userId
              and t.status <> com.tpsd.taskmanager.task.entity.TaskStatus.DONE
              and t.dueDate < :today
            """)
    long countOverdue(@Param("userId") Long userId, @Param("today") LocalDate today);
}
