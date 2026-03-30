package com.university.taskmanagement.service;

import com.university.taskmanagement.model.Project;
import com.university.taskmanagement.model.Task;
import com.university.taskmanagement.model.User;
import com.university.taskmanagement.repository.ProjectRepository;
import com.university.taskmanagement.repository.TaskRepository;
import com.university.taskmanagement.web.form.TaskForm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.NoSuchElementException;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserService userService;
    private final ProjectRepository projectRepository;

    public TaskService(TaskRepository taskRepository, UserService userService, ProjectRepository projectRepository) {
        this.taskRepository = taskRepository;
        this.userService = userService;
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public Page<Task> listTasks(String searchTitle, Long projectId, Long assigneeId, Pageable pageable) {
        User currentUser = getCurrentUserOrThrow();

        boolean hasSearch = searchTitle != null && !searchTitle.isBlank();
        boolean hasProject = projectId != null;
        boolean hasAssignee = assigneeId != null;

        User assignee = null;
        if (hasAssignee) {
            assignee = userService.findById(assigneeId).orElseThrow(() -> new NoSuchElementException("Assignee not found"));
        }

        if (hasProject) {
            // Ensure project belongs to current user. This is also used for query scope.
            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new NoSuchElementException("Project not found"));
            if (!project.getOwner().getId().equals(currentUser.getId())) {
                throw new NoSuchElementException("Project not found");
            }

            if (hasAssignee) {
                if (hasSearch) {
                    return taskRepository.findByProject_IdAndProject_OwnerAndAssigneeAndTitleContainingIgnoreCase(
                            projectId, currentUser, assignee, searchTitle, pageable
                    );
                }
                return taskRepository.findByProject_IdAndProject_OwnerAndAssignee(projectId, currentUser, assignee, pageable);
            }

            if (hasSearch) {
                return taskRepository.findByProject_IdAndProject_OwnerAndTitleContainingIgnoreCase(projectId, currentUser, searchTitle, pageable);
            }
            return taskRepository.findByProject_IdAndProject_Owner(projectId, currentUser, pageable);
        }

        // No project filter -> tasks from projects owned by current user.
        if (hasAssignee) {
            if (hasSearch) {
                return taskRepository.findByProject_OwnerAndAssigneeAndTitleContainingIgnoreCase(currentUser, assignee, searchTitle, pageable);
            }
            return taskRepository.findByProject_OwnerAndAssignee(currentUser, assignee, pageable);
        }

        if (hasSearch) {
            return taskRepository.findByProject_OwnerAndTitleContainingIgnoreCase(currentUser, searchTitle, pageable);
        }
        return taskRepository.findByProject_Owner(currentUser, pageable);
    }

    @Transactional
    public Task createTask(TaskForm form) {
        User currentUser = getCurrentUserOrThrow();

        // Defensive check beyond validation (to keep service consistent).
        if (form.getDueDate() == null || !form.getDueDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("dueDate must be in the future");
        }

        Project project = projectRepository.findById(form.getProjectId())
                .orElseThrow(() -> new NoSuchElementException("Project not found"));
        if (!project.getOwner().getId().equals(currentUser.getId())) {
            throw new NoSuchElementException("Project not found");
        }

        User assignee = userService.findById(form.getAssigneeId())
                .orElseThrow(() -> new NoSuchElementException("Assignee not found"));

        Task task = new Task();
        task.setTitle(form.getTitle());
        task.setDescription(form.getDescription());
        task.setDueDate(form.getDueDate());
        task.setPriority(form.getPriority());
        task.setStatus(form.getStatus());
        task.setProject(project);
        task.setAssignee(assignee);

        return taskRepository.save(task);
    }

    @Transactional
    public Task updateTask(Long taskId, TaskForm form) {
        Task existing = getTaskOwnedByCurrentUserOrThrow(taskId);

        if (form.getDueDate() == null || !form.getDueDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("dueDate must be in the future");
        }

        Project project = projectRepository.findById(form.getProjectId())
                .orElseThrow(() -> new NoSuchElementException("Project not found"));
        if (!project.getOwner().getId().equals(getCurrentUserOrThrow().getId())) {
            throw new NoSuchElementException("Project not found");
        }

        User assignee = userService.findById(form.getAssigneeId())
                .orElseThrow(() -> new NoSuchElementException("Assignee not found"));

        existing.setTitle(form.getTitle());
        existing.setDescription(form.getDescription());
        existing.setDueDate(form.getDueDate());
        existing.setPriority(form.getPriority());
        existing.setStatus(form.getStatus());
        existing.setProject(project);
        existing.setAssignee(assignee);

        return taskRepository.save(existing);
    }

    @Transactional
    public void deleteTask(Long taskId) {
        Task existing = getTaskOwnedByCurrentUserOrThrow(taskId);
        taskRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public Task getTaskForEdit(Long taskId) {
        return getTaskOwnedByCurrentUserOrThrow(taskId);
    }

    @Transactional
    public void updateTaskStatus(Long taskId, Task.Status status) {
        Task task = getTaskOwnedByCurrentUserOrThrow(taskId);
        task.setStatus(status);
        taskRepository.save(task);
    }

    private Task getTaskOwnedByCurrentUserOrThrow(Long taskId) {
        User currentUser = getCurrentUserOrThrow();
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchElementException("Task not found"));

        // Enforce "users can only manage tasks inside their own projects".
        if (task.getProject() == null || task.getProject().getOwner() == null || !task.getProject().getOwner().getId().equals(currentUser.getId())) {
            throw new NoSuchElementException("Task not found");
        }
        return task;
    }

    private User getCurrentUserOrThrow() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new IllegalStateException("Not authenticated");
        }
        return userService.findByUsername(auth.getName()).orElseThrow(() -> new NoSuchElementException("User not found"));
    }
}

