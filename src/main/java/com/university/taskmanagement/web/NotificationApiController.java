package com.university.taskmanagement.web;

import com.university.taskmanagement.model.Notification;
import com.university.taskmanagement.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationApiController {

    private final NotificationService notificationService;

    public NotificationApiController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getNotifications() {
        List<Notification> unreadNotifications = notificationService.getUnreadNotificationsForCurrentUser();
        long unreadCount = notificationService.getUnreadCountForCurrentUser();

        Map<String, Object> response = new HashMap<>();
        response.put("notifications", unreadNotifications);
        response.put("unreadCount", unreadCount);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/mark-read")
    public ResponseEntity<String> markAsRead(@PathVariable Long id) {
        try {
            notificationService.markAsRead(id);
            return ResponseEntity.ok("Notification marked as read");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @PostMapping("/mark-all-read")
    public ResponseEntity<String> markAllAsRead() {
        try {
            notificationService.markAllAsReadForCurrentUser();
            return ResponseEntity.ok("All notifications marked as read");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }
}
