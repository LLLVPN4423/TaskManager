package com.university.taskmanagement.repository;

import com.university.taskmanagement.model.Task;
import com.university.taskmanagement.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    // Tasks within projects owned by a given user
    Page<Task> findByProject_Owner(User owner, Pageable pageable);

    Page<Task> findByProject_OwnerAndTitleContainingIgnoreCase(User owner, String title, Pageable pageable);

    Page<Task> findByProject_OwnerAndAssignee(User owner, User assignee, Pageable pageable);

    Page<Task> findByProject_OwnerAndAssigneeAndTitleContainingIgnoreCase(
            User owner,
            User assignee,
            String title,
            Pageable pageable
    );

    // Tasks within a specific project (but still belonging to projects owned by a given user)
    Page<Task> findByProject_IdAndProject_Owner(Long projectId, User owner, Pageable pageable);

    Page<Task> findByProject_IdAndProject_OwnerAndTitleContainingIgnoreCase(
            Long projectId,
            User owner,
            String title,
            Pageable pageable
    );

    Page<Task> findByProject_IdAndProject_OwnerAndAssignee(Long projectId, User owner, User assignee, Pageable pageable);

    Page<Task> findByProject_IdAndProject_OwnerAndAssigneeAndTitleContainingIgnoreCase(
            Long projectId,
            User owner,
            User assignee,
            String title,
            Pageable pageable
    );

    // Methods for task reminder service
    List<Task> findByDueDateBetweenAndStatusNot(LocalDate startDate, LocalDate endDate, Task.Status status);
}

