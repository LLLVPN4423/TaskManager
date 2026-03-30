# NỘI DUNG CẬP NHẬT BÁO CÁO TỐT NGHIỆP

---

[VỊ TRÍ CHÈN VÀO BÁO CÁO: Thêm thành mục 3.2.4. Bảng notifications (Đẩy mục "Mối quan hệ" cũ xuống thành 3.2.5)]

### 3.2.4. Bảng notifications

Bảng `notifications` được thiết kế để lưu trữ các thông báo trong hệ thống, hỗ trợ cơ chế nhắc nhở tự động và thông báo tương tác. Schema của bảng được định nghĩa trong `Notification.java` với cấu trúc như sau:

```java
@Entity
@Table(name = "notifications")
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false)
    private Boolean isRead = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
```

**Cấu trúc chi tiết:**

- **id (BIGINT, Primary Key):** Định danh duy nhất cho mỗi thông báo, sử dụng `GenerationType.IDENTITY` để MySQL tự động tăng.
- **user_id (BIGINT, Foreign Key):** Khóa ngoại tham chiếu đến bảng `users`, xác định người nhận thông báo. Ràng buộc `optional = false` đảm bảo mỗi thông báo phải thuộc về một người dùng cụ thể.
- **message (VARCHAR(500), Not Null):** Nội dung thông báo với độ dài tối đa 500 ký tự, đủ để chứa các thông tin chi tiết về nhắc nhở task.
- **is_read (BOOLEAN, Not Null, Default: false):** Trạng thái đã đọc/chưa đọc của thông báo, sử dụng giá trị mặc định `false` để thông báo mới được đánh dấu là chưa đọc.
- **created_at (TIMESTAMP, Not Null):** Thời điểm tạo thông báo, sử dụng annotation `@CreationTimestamp` để Hibernate tự động gán thời gian hiện tại khi tạo record.

**Mối quan hệ với bảng users:**

Bảng `notifications` thiết lập mối quan hệ **Many-to-One** với bảng `users` thông qua `user_id`. Một người dùng có thể nhận nhiều thông báo, nhưng mỗi thông báo chỉ thuộc về một người dùng duy nhất. Ràng buộc tham chiếu này đảm bảo tính toàn vẹn dữ liệu và hỗ trợ các truy vấn hiệu quả theo user.

**Indexing và Performance:**

Repository `NotificationRepository.java` định nghĩa các truy vấn tối ưu:
- `findByUserAndIsReadFalseOrderByCreatedAtDesc()`: Lấy các thông báo chưa đọc theo thứ tự thời gian giảm dần
- `countByUserAndIsReadFalse()`: Đếm số thông báo chưa đọc cho badge counter
- `markAllAsReadForUser()`: Batch update để đánh dấu đọc tất cả thông báo

---

[VỊ TRÍ CHÈN VÀO BÁO CÁO: Thêm thành mục 3.3.4. Hệ thống nhắc nhở tự động và Tích hợp Lịch]

### 3.3.4. Hệ thống nhắc nhở tự động và Tích hợp Lịch

#### 3.3.4.1. Cơ chế Scheduled Task với @EnableScheduling

Hệ thống triển khai cơ chế nhắc nhở tự động sử dụng annotation `@EnableScheduling` của Spring Boot và `@Scheduled` cron job. Trong `TaskManagementApplication.java`, annotation `@EnableScheduling` được kích hoạt để enable scheduling functionality:

```java
@SpringBootApplication
@EnableScheduling
public class TaskManagementApplication {
    // ...
}
```

**Logic xử lý trong TaskReminderService.java:**

Service `TaskReminderService` implement cron job với tần suất chạy mỗi giờ (`cron = "0 0 * * * *"`), thực hiện các bước sau:

1. **Scanning Tasks Due Tomorrow:** 
   ```java
   LocalDate tomorrow = LocalDate.now().plusDays(1);
   List<Task> tasksDueTomorrow = taskRepository.findByDueDateBetweenAndStatusNot(
       startOfDay, endOfDay, Task.Status.COMPLETED);
   ```

2. **Tạo Notifications cho các bên liên quan:**
   - **Assignee Notification:** Thông báo trực tiếp cho người được giao task
   - **Project Owner Notification:** Thông báo cho chủ project về task sắp đến hạn

3. **Cleanup Old Notifications:** Tự động xóa thông báo cũ hơn 30 ngày để duy trì performance

**Cron Expression Analysis:**
- `"0 0 * * * *"`: Chạy vào phút 0 của mỗi giờ
- Các tham số: minute hour day month day-of-week
- Có thể điều chỉnh thành `"0 0 9 * * *"` để chạy hàng ngày lúc 9:00 AM cho production

#### 3.3.4.2. Tích hợp Google Calendar với Deep-Link Approach

Thay vì sử dụng OAuth2/SMTP phức tạp, hệ thống triển khai giải pháp deep-link an toàn thông qua `GoogleCalendarUtil.java`. Utility class này tạo URL động để tích hợp với Google Calendar:

**URL Generation Logic:**

```java
public static String generateGoogleCalendarUrl(Task task) {
    StringBuilder url = new StringBuilder("https://www.google.com/calendar/render?action=TEMPLATE");
    url.append("&text=").append(urlEncode(task.getTitle()));
    url.append("&details=").append(urlEncode(description));
    url.append("&dates=").append(formattedStart).append("/").append(formattedEnd);
    return url.toString();
}
```

**Đặc điểm kỹ thuật:**

1. **URL Template Format:** Sử dụng Google Calendar URL template với parameters:
   - `action=TEMPLATE`: Chế độ tạo sự kiện mới
   - `text`: Tiêu đề task
   - `details`: Mô tả chi tiết (bao gồm project, assignee, priority)
   - `dates`: Thời gian bắt đầu/kết thúc theo format `YYYYMMDDTHHmmssZ`

2. **Date Formatting:** 
   - **Start Time:** Due date lúc 9:00 AM
   - **End Time:** Due date lúc 5:00 PM
   - **UTC Conversion:** Sử dụng `ZoneOffset.UTC` để đảm bảo compatibility

3. **Security Considerations:**
   - **No OAuth Required:** Không cần access token hay API keys
   - **No SMTP Dependencies:** Không phụ thuộc vào email server
   - **Client-Side Integration:** Toàn bộ logic xử lý ở client-side

**Advantages over OAuth2/SMTP:**

- **Zero Configuration:** Không cần setup Google Cloud Console hay SMTP server
- **Universal Compatibility:** Hoạt động trên mọi browser có Google Calendar
- **Native Reminders:** User nhận native phone notifications qua Google Calendar
- **Demo-Friendly:** Lý tưởng cho university defense presentation

---

[VỊ TRÍ CHÈN VÀO BÁO CÁO: Thêm thành mục 4.6. Các tính năng tương tác nâng cao]

### 4.6. Các tính năng tương tác nâng cao

#### 4.6.1. Hệ thống Thông báo In-App với Notification Bell

Hệ thống triển khai notification bell trong navbar với cơ chế real-time polling, cung cấp trải nghiệm người dùng hiện đại và tiện lợi.

**UI Components:**

- **Notification Bell Icon:** Được implement trong `fragments.html` với SVG icon và badge counter động
- **Unread Counter Badge:** Hiển thị số lượng thông báo chưa đọc với styling đỏ nổi bật
- **Dropdown Menu:** Hiển thị danh sách thông báo với options để mark as read

**Technical Implementation:**

```html
<button id="notification-bell" class="relative p-2 text-white hover:bg-white/10 rounded-lg">
    <svg class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <!-- Bell Icon SVG -->
    </svg>
    <span id="notification-badge" class="absolute -top-1 -right-1 h-5 w-5 bg-red-500 text-white text-xs rounded-full">
        <!-- Dynamic Counter -->
    </span>
</button>
```

**JavaScript Integration:**

- **AJAX Polling:** Sử dụng `fetch('/api/notifications')` để load notifications
- **Dynamic Rendering:** JavaScript render notifications với time formatting ("2 min ago", "1 hour ago")
- **CSRF Protection:** Tích hợp Spring Security CSRF tokens cho security

[HỌC SINH CHÈN ẢNH CHUÔNG THÔNG BÁO TẠI ĐÂY]

*Hình 4.6.1: Notification Bell với unread counter badge và dropdown menu*

#### 4.6.2. Interactive Status Badge với Dropdown UI

Thay vì static text status, hệ thống triển khai interactive dropdown cho phép người dùng thay đổi trạng thái task chỉ với một click, nâng cao significantly user experience.

**UI Design:**

- **Color-Coded Badges:** 
  - PENDING: Gray (`bg-gray-100 text-gray-800`)
  - IN_PROGRESS: Blue (`bg-blue-100 text-blue-800`)
  - COMPLETED: Green (`bg-green-100 text-green-800`)

- **Dropdown Menu:** Hiển thị 3 options với preview badges và descriptions
- **Hover Effects:** Smooth transitions và visual feedback

**AJAX Status Update:**

```javascript
function updateTaskStatus(taskId, newStatus) {
    fetch('/tasks/' + taskId + '/status', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
            'X-CSRF-TOKEN': csrfToken
        },
        body: 'status=' + newStatus
    })
    .then(response => response.text())
    .then(data => {
        if (data.includes('successfully')) {
            location.reload(); // Refresh to show updated status
        }
    });
}
```

**Backend Endpoint:**

Controller `TaskController.java` implement REST endpoint cho status updates:

```java
@PostMapping("/tasks/{id}/status")
@ResponseBody
public String updateTaskStatus(@PathVariable("id") Long id, String status) {
    Task.Status newStatus = Task.Status.valueOf(status.toUpperCase());
    taskService.updateTaskStatus(id, newStatus);
    return "Status updated successfully";
}
```

[HỌC SINH CHÈN ẢNH ĐỔI TRẠNG THÁI TASK TẠI ĐÂY]

*Hình 4.6.2: Interactive Status Badge dropdown với color-coded options*

#### 4.6.3. Google Calendar Deep-Link Integration

Mỗi task card được trang bị "📅 Calendar" button cho phép user trực tiếp thêm task vào Google Calendar, tận dụng native reminder system của Google.

**Button Implementation:**

```html
<a th:href="${@googleCalendarUtil.generateGoogleCalendarUrl(task)}" 
   target="_blank"
   class="text-green-600 hover:text-green-900 text-sm font-medium inline-flex items-center">
    <svg class="mr-1 h-4 w-4" viewBox="0 0 24 24" fill="currentColor">
        <!-- Calendar Icon SVG -->
    </svg>
    Calendar
</a>
```

**URL Generation Features:**

- **Auto-Populated Fields:** Title, description, project info, assignee details
- **Smart Time Scheduling:** 9:00 AM - 5:00 PM on due date
- **Cross-Platform:** Works on desktop, mobile, tablet browsers
- **No Authentication Required:** Direct deep-link integration

---

[VỊ TRÍ CHÈN VÀO BÁO CÁO: Thay thế hoàn toàn nội dung mục 5.2.1 hiện tại]

### 5.2.1. Tích hợp Push Notification Real-time với WebSocket

Với việc đã triển khai thành công hệ thống notification cơ bản, bước phát triển tiếp theo là nâng cấp từ polling-based sang real-time push notification sử dụng WebSocket technology. Sự nâng cấp này sẽ mang lại trải nghiệm enterprise-grade với latency gần như bằng không.

**Technical Architecture:**

1. **WebSocket Configuration:** 
   - Implement `@EnableWebSocket` và `WebSocketConfigurer`
   - Setup `SockJS` fallback cho browser không hỗ trợ WebSocket
   - Configure message broker với `@EnableWebSocketMessageBroker`

2. **Real-time Notification Broadcasting:**
   ```java
   @MessageMapping("/notifications/send")
   public void sendNotification(NotificationMessage message) {
       simpMessagingTemplate.convertAndSendToUser(
           message.getUserId(), 
           "/queue/notifications", 
           message
       );
   }
   ```

3. **Client-Side Integration:**
   - Sử dụng `SockJS` và `Stomp.js` cho WebSocket connection
   - Implement auto-reconnection và heartbeat mechanism
   - Replace polling AJAX với real-time subscription

**Performance Benefits:**

- **Zero Latency:** Notifications delivered immediately khi có sự kiện
- **Reduced Server Load:** Eliminate periodic polling requests
- **Scalability:** Support thousands concurrent connections với Spring WebSocket
- **Mobile Optimization:** Native WebSocket support trên iOS/Android browsers

**Implementation Roadmap:**

- **Phase 1:** WebSocket setup và basic notification broadcasting
- **Phase 2:** Advanced features (typing indicators, read receipts)
- **Phase 3:** Multi-device synchronization và offline support
- **Phase 4:** Analytics và notification performance monitoring

**Enterprise Considerations:**

Sự nâng cấp này sẽ định vị hệ thống ở mức enterprise-ready, phù hợp cho các tổ chức lớn yêu cầu real-time collaboration và instant notification delivery.
