package com.tpsd.labs.ch11.app;

import com.tpsd.labs.ch11.domain.Task;
import java.util.List;
import java.util.Optional;

/** Persistence port. The capstone implements this with Spring Data JPA and PostgreSQL. */
public interface TaskRepository {

    Task save(Task task);

    Optional<Task> findById(long id);

    List<Task> findAll();
}
