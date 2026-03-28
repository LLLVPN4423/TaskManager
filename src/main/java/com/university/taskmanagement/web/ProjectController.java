package com.university.taskmanagement.web;

import com.university.taskmanagement.model.Project;
import com.university.taskmanagement.service.ProjectService;
import com.university.taskmanagement.service.UserService;
import com.university.taskmanagement.web.form.ProjectForm;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ProjectController {

    private final ProjectService projectService;
    private final UserService userService;

    public ProjectController(ProjectService projectService, UserService userService) {
        this.projectService = projectService;
        this.userService = userService;
    }

    @GetMapping("/projects")
    public String projects(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        var currentUser = userService.findByUsername(auth.getName()).orElse(null);

        List<Project> projects;
        if (currentUser != null) {
            projects = projectService.getProjectsByOwner(currentUser);
        } else {
            projects = List.of();
        }

        model.addAttribute("projects", projects);
        return "projects";
    }

    @GetMapping("/projects/new")
    public String newProjectForm(Model model) {
        model.addAttribute("projectForm", new ProjectForm());
        return "project_form";
    }

    @PostMapping("/projects/new")
    public String createProject(
            @Valid @ModelAttribute("projectForm") ProjectForm projectForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return "project_form";
        }

        try {
            projectService.createProject(projectForm.getName(), projectForm.getDescription());
            redirectAttributes.addFlashAttribute("successMessage", "Project created successfully!");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/projects";
    }
}

