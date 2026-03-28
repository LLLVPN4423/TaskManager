package com.university.taskmanagement.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller for handling root URL and home page routing
 */
@Controller
public class HomeController {

    /**
     * Handles the root URL ("/") and redirects to the tasks dashboard
     * @return redirect to tasks page
     */
    @GetMapping("/")
    public String home() {
        return "redirect:/tasks";
    }

    /**
     * Handles "/home" URL and redirects to the tasks dashboard
     * @return redirect to tasks page
     */
    @GetMapping("/home")
    public String homeRedirect() {
        return "redirect:/tasks";
    }
}
