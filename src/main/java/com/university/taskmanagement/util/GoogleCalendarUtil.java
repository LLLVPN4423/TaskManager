package com.university.taskmanagement.util;

import com.university.taskmanagement.model.Task;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public class GoogleCalendarUtil {

    private static final DateTimeFormatter GOOGLE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    /**
     * Generates a Google Calendar URL for creating an event from a task
     * 
     * @param task The task to convert to calendar event
     * @return Google Calendar URL
     */
    public static String generateGoogleCalendarUrl(Task task) {
        StringBuilder url = new StringBuilder("https://www.google.com/calendar/render?action=TEMPLATE");
        
        // Add title
        url.append("&text=").append(urlEncode(task.getTitle()));
        
        // Add description with project info
        String description = task.getDescription();
        if (description == null || description.trim().isEmpty()) {
            description = "Task from project: " + task.getProject().getName();
        } else {
            description = description + "\n\nProject: " + task.getProject().getName() + 
                          "\nAssignee: " + task.getAssignee().getFullName() +
                          "\nPriority: " + task.getPriority();
        }
        url.append("&details=").append(urlEncode(description));
        
        // Add dates - set event for the due date from 9:00 AM to 5:00 PM
        LocalDate dueDate = task.getDueDate();
        LocalDateTime startTime = dueDate.atTime(9, 0); // 9:00 AM
        LocalDateTime endTime = dueDate.atTime(17, 0);   // 5:00 PM
        
        // Format dates for Google Calendar (UTC)
        String formattedStart = startTime.atOffset(ZoneOffset.UTC).format(GOOGLE_DATE_FORMAT);
        String formattedEnd = endTime.atOffset(ZoneOffset.UTC).format(GOOGLE_DATE_FORMAT);
        
        url.append("&dates=").append(formattedStart).append("/").append(formattedEnd);
        
        return url.toString();
    }

    /**
     * Simple URL encoding (handles spaces and special characters)
     */
    private static String urlEncode(String text) {
        if (text == null) {
            return "";
        }
        return text.replace(" ", "%20")
                  .replace("&", "%26")
                  .replace("=", "%3D")
                  .replace("#", "%23")
                  .replace("?", "%3F")
                  .replace("\n", "%0A");
    }

    /**
     * Generates a shorter URL for sharing
     */
    public static String generateShortGoogleCalendarUrl(Task task) {
        String fullUrl = generateGoogleCalendarUrl(task);
        // For demo purposes, return full URL
        // In production, you could use URL shortening services
        return fullUrl;
    }
}
