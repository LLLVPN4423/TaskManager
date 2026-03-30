package com.university.taskmanagement.web;

import com.university.taskmanagement.model.Project;
import com.university.taskmanagement.model.Task;
import com.university.taskmanagement.model.User;
import com.university.taskmanagement.service.ProjectService;
import com.university.taskmanagement.service.TaskService;
import com.university.taskmanagement.service.UserService;
import com.university.taskmanagement.web.form.TaskForm;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Controller
@RequestMapping
public class TaskController {

    private final TaskService taskService;
    private final ProjectService projectService;
    private final UserService userService;

    public TaskController(TaskService taskService, ProjectService projectService, UserService userService) {
        this.taskService = taskService;
        this.projectService = projectService;
        this.userService = userService;
    }

    @GetMapping("/tasks")
    public String tasks(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "projectId", required = false) Long projectId,
            @RequestParam(name = "assigneeId", required = false) Long assigneeId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "5") int size,
            @RequestParam(name = "sort", defaultValue = "dueDate") String sort,
            @RequestParam(name = "dir", defaultValue = "asc") String dir,
            Model model
    ) {
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;

        // Map friendly sort keys to entity property names.
        String sortProperty = switch (sort) {
            case "priority" -> "priority";
            case "dueDate" -> "dueDate";
            default -> "dueDate";
        };

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortProperty));
        User currentUser = getCurrentUserOrThrow();
        model.addAttribute("projects", projectService.getProjectsByOwner(currentUser));
        model.addAttribute("users", userService.getAllUsers());

        Page<Task> tasksPage = taskService.listTasks(q, projectId, assigneeId, pageable);

        model.addAttribute("tasksPage", tasksPage);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("size", size);
        model.addAttribute("page", page);
        model.addAttribute("sort", sortProperty);
        model.addAttribute("dir", direction.name().toLowerCase());
        model.addAttribute("projectId", projectId);
        model.addAttribute("assigneeId", assigneeId);
        return "tasks";
    }

    @GetMapping("/tasks/new")
    public String newTaskForm(Model model) {
        TaskForm taskForm = new TaskForm();
        taskForm.setPriority(Task.Priority.MEDIUM);
        taskForm.setStatus(Task.Status.PENDING);

        List<Project> allProjects = projectService.getAllProjects();
        List<User> allUsers = userService.getAllUsers();
        User currentUser = getCurrentUserOrThrow();

        // Default: first project owned by current user (fallback: any project).
        Long defaultProjectId = allProjects.stream()
                .filter(p -> p.getOwner() != null && p.getOwner().getId() != null && p.getOwner().getId().equals(currentUser.getId()))
                .map(Project::getId)
                .findFirst()
                .orElse(allProjects.isEmpty() ? null : allProjects.get(0).getId());

        taskForm.setProjectId(defaultProjectId);
        taskForm.setAssigneeId(currentUser.getId());

        model.addAttribute("taskForm", taskForm);
        model.addAttribute("projects", allProjects);
        model.addAttribute("users", allUsers);
        model.addAttribute("priorities", Arrays.asList(Task.Priority.values()));
        model.addAttribute("statuses", Arrays.asList(Task.Status.values()));
        model.addAttribute("formTitle", "Create Task");
        model.addAttribute("actionUrl", "/tasks/new");
        return "task_form";
    }

    @PostMapping("/tasks/new")
    public String createTask(
            @Valid @ModelAttribute("taskForm") TaskForm taskForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            addFormModel(model);
            model.addAttribute("formTitle", "Create Task");
            model.addAttribute("actionUrl", "/tasks/new");
            model.addAttribute("priorities", Arrays.asList(Task.Priority.values()));
            model.addAttribute("statuses", Arrays.asList(Task.Status.values()));
            return "task_form";
        }

        try {
            taskService.createTask(taskForm);
            redirectAttributes.addFlashAttribute("successMessage", "Task created successfully!");
            return "redirect:/tasks";
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/tasks";
        }
    }

    @GetMapping("/tasks/{id}/edit")
    public String editTaskForm(@PathVariable("id") Long id, Model model) {
        Task task;
        try {
            task = taskService.getTaskForEdit(id);
        } catch (Exception ex) {
            throw new ResponseStatusException(NOT_FOUND, "Task not found");
        }

        TaskForm taskForm = new TaskForm();
        taskForm.setTitle(task.getTitle());
        taskForm.setDescription(task.getDescription());
        taskForm.setDueDate(task.getDueDate());
        taskForm.setPriority(task.getPriority());
        taskForm.setStatus(task.getStatus());
        taskForm.setProjectId(task.getProject().getId());
        taskForm.setAssigneeId(task.getAssignee().getId());

        model.addAttribute("taskForm", taskForm);
        model.addAttribute("projects", projectService.getAllProjects());
        model.addAttribute("users", userService.getAllUsers());
        model.addAttribute("priorities", Arrays.asList(Task.Priority.values()));
        model.addAttribute("statuses", Arrays.asList(Task.Status.values()));
        model.addAttribute("formTitle", "Edit Task");
        model.addAttribute("actionUrl", "/tasks/" + id + "/edit");
        model.addAttribute("taskId", id);
        return "task_form";
    }

    @PostMapping("/tasks/{id}/edit")
    public String updateTask(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("taskForm") TaskForm taskForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            addFormModel(model);
            model.addAttribute("priorities", Arrays.asList(Task.Priority.values()));
            model.addAttribute("statuses", Arrays.asList(Task.Status.values()));
            model.addAttribute("formTitle", "Edit Task");
            model.addAttribute("actionUrl", "/tasks/" + id + "/edit");
            model.addAttribute("taskId", id);
            return "task_form";
        }

        taskService.updateTask(id, taskForm);
        redirectAttributes.addFlashAttribute("successMessage", "Task updated successfully!");
        return "redirect:/tasks";
    }

    @PostMapping("/tasks/{id}/delete")
    public String deleteTask(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        taskService.deleteTask(id);
        redirectAttributes.addFlashAttribute("successMessage", "Task deleted!");
        return "redirect:/tasks";
    }

    @PostMapping("/tasks/{id}/status")
    @ResponseBody
    public String updateTaskStatus(@PathVariable("id") Long id, String status) {
        try {
            Task.Status newStatus = Task.Status.valueOf(status.toUpperCase());
            taskService.updateTaskStatus(id, newStatus);
            return "Status updated successfully";
        } catch (Exception e) {
            return "Error updating status: " + e.getMessage();
        }
    }

    private void addFormModel(Model model) {
        // Used after validation failures to repopulate dropdowns.
        model.addAttribute("projects", projectService.getProjectsByOwner(getCurrentUserOrThrow()));
        model.addAttribute("users", userService.getAllUsers());
    }

    private User getCurrentUserOrThrow() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new IllegalStateException("Not authenticated");
        }
        return userService.findByUsername(auth.getName()).orElseThrow(() -> new NoSuchElementException("User not found"));
    }
}

