package com.university.taskmanagement.service;

import com.university.taskmanagement.model.Notification;
import com.university.taskmanagement.model.Task;
import com.university.taskmanagement.model.User;
import com.university.taskmanagement.repository.NotificationRepository;
import com.university.taskmanagement.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class TaskReminderService {

    private static final Logger logger = LoggerFactory.getLogger(TaskReminderService.class);

    private final TaskRepository taskRepository;
    private final NotificationRepository notificationRepository;
    private final UserService userService;

    public TaskReminderService(TaskRepository taskRepository, 
                              NotificationRepository notificationRepository,
                              UserService userService) {
        this.taskRepository = taskRepository;
        this.notificationRepository = notificationRepository;
        this.userService = userService;
    }

    /**
     * Runs every hour to check for tasks due in 24 hours
     * Cron expression: minute hour day month day-of-week
     * "0 0 * * * *" = At minute 0 of every hour
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void checkDueDateReminders() {
        logger.info("Running due date reminder check at {}", LocalDateTime.now());
        
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalDate startOfDay = tomorrow.atStartOfDay().toLocalDate();
        LocalDate endOfDay = tomorrow.atTime(LocalTime.MAX).toLocalDate();
        
        // Find all tasks due tomorrow
        List<Task> tasksDueTomorrow = taskRepository.findByDueDateBetweenAndStatusNot(
            startOfDay, endOfDay, Task.Status.COMPLETED);
        
        logger.info("Found {} tasks due tomorrow", tasksDueTomorrow.size());
        
        for (Task task : tasksDueTomorrow) {
            try {
                sendReminderNotification(task);
            } catch (Exception e) {
                logger.error("Error sending reminder for task {}: {}", task.getId(), e.getMessage());
            }
        }
        
        // Clean up old notifications (older than 30 days)
        cleanupOldNotifications();
    }

    @Transactional
    public void sendReminderNotification(Task task) {
        // Send notification to task assignee
        Notification assigneeNotification = new Notification(
            task.getAssignee(),
            String.format("📅 Task Reminder: \"%s\" is due tomorrow! (Project: %s)", 
                task.getTitle(), task.getProject().getName())
        );
        notificationRepository.save(assigneeNotification);
        
        // Send notification to project owner
        Notification ownerNotification = new Notification(
            task.getProject().getOwner(),
            String.format("📅 Task Reminder: Task \"%s\" assigned to %s is due tomorrow! (Project: %s)", 
                task.getTitle(), task.getAssignee().getFullName(), task.getProject().getName())
        );
        notificationRepository.save(ownerNotification);
        
        logger.info("Sent reminders for task {} to assignee {} and owner {}", 
            task.getId(), task.getAssignee().getUsername(), task.getProject().getOwner().getUsername());
    }

    @Transactional
    public void cleanupOldNotifications() {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        
        // Get all users and clean up their old notifications
        List<User> allUsers = userService.getAllUsers();
        for (User user : allUsers) {
            int deletedCount = notificationRepository.deleteOldNotifications(user, thirtyDaysAgo);
            if (deletedCount > 0) {
                logger.info("Cleaned up {} old notifications for user {}", deletedCount, user.getUsername());
            }
        }
    }

    /**
     * Manual trigger for testing purposes
     */
    @Transactional
    public void triggerManualCheck() {
        logger.info("Manual trigger of due date reminder check");
        checkDueDateReminders();
    }
}
