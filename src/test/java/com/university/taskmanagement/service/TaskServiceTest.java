package com.university.taskmanagement.service;

import com.university.taskmanagement.model.Project;
import com.university.taskmanagement.model.Task;
import com.university.taskmanagement.model.User;
import com.university.taskmanagement.repository.ProjectRepository;
import com.university.taskmanagement.repository.TaskRepository;
import com.university.taskmanagement.web.form.TaskForm;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserService userService;

    @Mock
    private ProjectRepository projectRepository;

    private TaskService taskService;

    private User owner;
    private User assignee;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository, userService, projectRepository);

        owner = new User("owner", "ignored", "Owner FullName", User.Role.ROLE_USER);
        assignee = new User("assignee", "ignored", "Assignee FullName", User.Role.ROLE_USER);

        // TaskService uses IDs in ownership checks; set them via reflection.
        ReflectionTestUtils.setField(owner, "id", 1L);
        ReflectionTestUtils.setField(assignee, "id", 2L);

        Authentication auth = new UsernamePasswordAuthenticationToken(owner.getUsername(), "password");
        SecurityContextHolder.getContext().setAuthentication(auth);

        when(userService.findByUsername(owner.getUsername())).thenReturn(Optional.of(owner));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createTask_shouldLinkToProjectAndAssignee_andSave() {
        Long projectId = 10L;

        Project project = new Project("P1", "desc", owner);
        ReflectionTestUtils.setField(project, "id", projectId);

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userService.findById(assignee.getId())).thenReturn(Optional.of(assignee));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskForm form = new TaskForm();
        form.setTitle("Task title");
        form.setDescription("Task description");
        form.setDueDate(LocalDate.now().plusDays(1));
        form.setPriority(Task.Priority.HIGH);
        form.setStatus(Task.Status.IN_PROGRESS);
        form.setProjectId(projectId);
        form.setAssigneeId(assignee.getId());

        Task created = taskService.createTask(form);

        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(taskCaptor.capture());

        Task saved = taskCaptor.getValue();
        assertNotNull(saved);

        assertEquals(form.getTitle(), saved.getTitle());
        assertEquals(form.getDescription(), saved.getDescription());
        assertEquals(form.getDueDate(), saved.getDueDate());
        assertEquals(form.getPriority(), saved.getPriority());
        assertEquals(form.getStatus(), saved.getStatus());

        assertNotNull(saved.getProject());
        assertEquals(projectId, saved.getProject().getId());

        assertNotNull(saved.getAssignee());
        assertEquals(assignee.getId(), saved.getAssignee().getId());

        assertSame(saved, created);
    }
}

