# Chương 3: Phân tích và Thiết kế hệ thống

## 3.1. Phân tích Use Case

### 3.1.1. Các Actors chính

Hệ thống quản lý nhiệm vụ được thiết kế với một actor chính là **User (Người dùng)**, đại diện cho các cá nhân sử dụng hệ thống để quản lý công việc và dự án của họ. User trong hệ thống có thể là sinh viên, giảng viên, hoặc bất kỳ cá nhân nào cần tổ chức công việc theo cấu trúc phân cấp. Mỗi User được xác định duy nhất thông qua username và password, với các thông tin bổ sung như fullName và role (ROLE_USER hoặc ROLE_ADMIN). User là actor duy nhất trong hệ thống này, đảm bảo mô hình bảo mật đơn giản nhưng hiệu quả, nơi mỗi người dùng chỉ có thể truy cập và quản lý các dự án và nhiệm vụ của chính mình.

### 3.1.2. Các Use Case cốt lõi

**Use Case 1: Register (Đăng ký tài khoản)**
User thực hiện đăng ký tài khoản mới để bắt đầu sử dụng hệ thống. Quá trình này bao gồm việc cung cấp username (duy nhất trong hệ thống), password (sẽ được mã hóa bằng BCrypt), và fullName. Sau khi đăng ký thành công, User được tự động gán role ROLE_USER và có thể ngay lập tức đăng nhập vào hệ thống. Use case này đảm bảo rằng hệ thống có thể onboard người dùng mới một cách tự động mà không cần can thiệp từ administrator. Form đăng ký được implement thông qua `RegisterForm` class và được xử lý bởi `AuthController`.

**Use Case 2: Login (Đăng nhập)**
User xác thực danh tính để truy cập các chức năng được bảo vệ của hệ thống. Quá trình login sử dụng Spring Security với form-based authentication, nơi User nhập username và password. `CustomUserDetailsService` sẽ tìm kiếm User trong database thông qua `UserRepository`, sau đó `BCryptPasswordEncoder` so sánh password được cung cấp với password đã mã hóa. Authentication thành công sẽ tạo SecurityContext và redirect User đến trang tasks dashboard. Use case này là gateway cho tất cả các chức năng khác của hệ thống.

**Use Case 3: Create Project (Tạo dự án mới)**
User tạo một dự án mới để nhóm các nhiệm vụ liên quan lại với nhau. Mỗi Project được định nghĩa bằng name (bắt buộc), description (tùy chọn), và được tự động gán owner là User hiện tại đang đăng nhập. Quan trọng nhất, một Project không thể tồn tại mà không có owner, được enforce thông qua `@ManyToOne(optional = false)` annotation trong `Project` entity. Use case này được implement trong `ProjectController.createProject()` method, sử dụng `ProjectService` để xử lý logic nghiệp vụ và `ProjectRepository` để lưu vào database.

**Use Case 4: Create Task (Tạo nhiệm vụ mới)**
User tạo một nhiệm vụ mới bên trong một dự án có sẵn. Đây là use case quan trọng nhất và có ràng buộc chặt chẽ nhất: **một Task PHẢI thuộc về một Project**. Ràng buộc này được enforce thông qua `@ManyToOne(optional = false)` annotation trong `Task` entity, với `@JoinColumn(name = "project_id", nullable = false)`. Ngoài ra, mỗi Task cũng phải có một assignee (người được giao) thông qua `@ManyToOne(optional = false)` với User. Task còn có các thuộc tính bắt buộc khác như title, dueDate, và các thuộc tính tùy chọn như description, priority, và status. Use case này được xử lý bởi `TaskController.newTaskForm()` và `TaskController.createTask()` methods, với validation logic trong `TaskService`.

## 3.2. Thiết kế Cơ sở dữ liệu (Database Schema)

### 3.2.1. Bảng `users`

Bảng `users` lưu trữ thông tin người dùng với cấu trúc sau:
- `id` (BIGINT, PRIMARY KEY, AUTO_INCREMENT): Định danh duy nhất cho mỗi user
- `username` (VARCHAR(50), UNIQUE, NOT NULL): Tên đăng nhập, đảm bảo tính duy nhất trong toàn hệ thống
- `password` (VARCHAR(255), NOT NULL): Mật khẩu đã được mã hóa bằng BCrypt
- `full_name` (VARCHAR(100), NOT NULL): Tên đầy đủ của người dùng
- `role` (VARCHAR(20), NOT NULL, DEFAULT 'ROLE_USER'): Vai trò của người dùng trong hệ thống

Constraint `UNIQUE` trên `username` là cực kỳ quan trọng để đảm bảo không có hai user nào có cùng tên đăng nhập, tránh nhầm lẫn trong quá trình authentication. Password field có độ dài 255 characters để đảm bảo đủ space cho BCrypt hash output. Role field sử dụng enum storage để đảm bảo tính nhất quán của dữ liệu.

### 3.2.2. Bảng `projects`

Bảng `projects` lưu trữ thông tin dự án với cấu trúc:
- `id` (BIGINT, PRIMARY KEY, AUTO_INCREMENT): Định danh duy nhất cho mỗi project
- `name` (VARCHAR(150), NOT NULL): Tên dự án, bắt buộc phải có
- `description` (VARCHAR(1000)): Mô tả chi tiết về dự án
- `created_at` (TIMESTAMP, NOT NULL): Thời điểm tạo dự án, tự động generated
- `owner_id` (BIGINT, NOT NULL, FOREIGN KEY): Tham chiếu đến `users.id`

Ràng buộc `owner_id NOT NULL` được implement thông qua `@ManyToOne(optional = false)` trong `Project` entity, đảm bảo mỗi project phải có một chủ sở hữu rõ ràng. Đây là constraint quan trọng nhất trong thiết kế database vì nó enforce ownership model, nơi mỗi user chỉ có thể quản lý các project của mình. Foreign key constraint đảm bảo referential integrity, ngăn chặn việc có project trỏ đến một user không tồn tại.

### 3.2.3. Bảng `tasks`

Bảng `tasks` lưu trữ thông tin nhiệm vụ với cấu trúc phức tạp nhất:
- `id` (BIGINT, PRIMARY KEY, AUTO_INCREMENT): Định danh duy nhất cho mỗi task
- `title` (VARCHAR(150), NOT NULL): Tiêu đề nhiệm vụ, bắt buộc
- `description` (VARCHAR(1000)): Mô tả chi tiết về nhiệm vụ
- `due_date` (DATE, NOT NULL): Hạn chờ hoàn thành
- `priority` (VARCHAR(20), NOT NULL, DEFAULT 'MEDIUM'): Mức độ ưu tiên
- `status` (VARCHAR(20), NOT NULL, DEFAULT 'PENDING'): Trạng thái hiện tại
- `assignee_id` (BIGINT, NOT NULL, FOREIGN KEY): Tham chiếu đến `users.id`
- `project_id` (BIGINT, NOT NULL, FOREIGN KEY): Tham chiếu đến `projects.id`

Hai ràng buộc quan trọng nhất trong bảng này là `assignee_id NOT NULL` và `project_id NOT NULL`, được implement thông qua `@ManyToOne(optional = false)` trong `Task` entity. Ràng buộc `project_id NOT NULL` đặc biệt quan trọng vì nó enforce hierarchical structure của hệ thống: không thể có task tồn tại mà không thuộc về một project. Điều này đảm bảo tính toàn vẹn dữ liệu và enforce business rule cốt lõi của hệ thống. Ràng buộc `assignee_id NOT NULL` đảm bảo mỗi task đều có người chịu trách nhiệm, tránh tình trạng task "orphaned".

### 3.2.4. Mối quan hệ giữa các bảng

Mối quan hệ giữa các bảng được thiết kế theo mô hình star schema với `users` ở trung tâm:
- `users` 1:N `projects` (một user có thể có nhiều projects)
- `users` 1:N `tasks` (một user có thể được assign nhiều tasks)
- `projects` 1:N `tasks` (một project có thể chứa nhiều tasks)

Các foreign key constraints đảm bảo referential integrity và cascade operations được thực hiện một cách cẩn thận để maintain data consistency. Các `orphanRemoval = true` annotations đảm bảo khi một project bị xóa, tất cả tasks liên quan cũng bị xóa, preventing orphaned records.

## 3.3. Thiết kế Luồng xử lý nghiệp vụ (Business Logic)

### 3.3.1. Logic trong TaskController và TaskService

**TaskController** đóng vai trò là entry point cho tất cả các operations liên quan đến tasks, implement theo RESTful principles. Controller này có 5 main endpoints:

1. `GET /tasks`: Display task dashboard với filtering và pagination
2. `GET /tasks/new`: Show form để tạo task mới
3. `POST /tasks/new`: Process task creation với validation
4. `GET /tasks/{id}/edit`: Show form để edit task
5. `POST /tasks/{id}/edit`: Process task update

Trong `TaskController.tasks()` method, logic xử lý pagination được implement một cách tinh vi. Method nhận các parameters: `page` (0-based), `size` (default 5), `sort` (dueDate hoặc priority), và `dir` (asc/desc). Spring Data's `Pageable` object được tạo ra với `PageRequest.of(page, size, Sort.by(direction, sortProperty))`. Sort direction được xác định dựa trên `dir` parameter, và sort property được mapped từ friendly names sang entity field names thông qua switch statement.

**TaskService** chứa core business logic và security scoping. Trong `TaskService.listTasks()` method, security được enforce ở tầng service để đảm bảo data access control. Method này:
1. Lấy current user thông qua `getCurrentUserOrThrow()`
2. Validate project ownership khi `projectId` được specified
3. Build dynamic query dựa trên search parameters
4. Return `Page<Task>` object chứa cả data và pagination metadata

Validation logic trong `TaskService.createTask()` đảm bảo rằng:
- Project được specified phải thuộc về current user
- Assignee phải là một valid user trong hệ thống
- All required fields được populated

### 3.3.2. Pagination và Filtering Implementation

Pagination được implement sử dụng Spring Data JPA's `Pageable` interface một cách hiệu quả. Khi user request `/tasks?page=0&size=5&sort=dueDate&dir=asc`, Spring Boot tự động tạo `Pageable` object với:
- `Pageable.getPageNumber()`: 0
- `Pageable.getPageSize()`: 5
- `Pageable.getSort()`: Sort.by(Sort.Direction.ASC, "dueDate")

`TaskRepository` extends `JpaRepository<Task, Long>` để inherit pagination support. Custom filtering được implement trong `TaskService.listTasks()` method thông qua dynamic query building:

```java
boolean hasSearch = searchTitle != null && !searchTitle.isBlank();
boolean hasProject = projectId != null;
boolean hasAssignee = assigneeId != null;
```

Dựa trên các boolean flags này, service layer sẽ gọi appropriate repository methods. Spring Data JPA's query derivation mechanism được sử dụng để generate SQL queries động. Ví dụ, khi cả search và project filter được specified, query sẽ include WHERE clauses cho cả title search và project ownership.

Filtering logic trong controller cũng maintain state across pagination links. Khi user navigate đến page 2, tất cả filter parameters (q, projectId, assigneeId, sort, dir) được preserved trong pagination URLs để maintain user context.

### 3.3.3. Authentication Flow và User Context Management

Authentication flow được implement một cách comprehensive trong hệ thống, bắt đầu từ `SecurityConfig` class. `SecurityFilterChain` được configured với:
- Form login tại `/login` page
- Custom `UserDetailsService` implementation
- BCrypt password encoding
- CSRF protection enabled

`CustomUserDetailsService` implement `UserDetailsService` interface và override `loadUserByUsername()` method. Method này:
1. Sử dụng `UserRepository.findByUsername()` để tìm user
2. Throw `UsernameNotFoundException` nếu user không tồn tại
3. Convert `User.Role` enum thành `SimpleGrantedAuthority`
4. Return Spring Security's `UserDetails` object

User context extraction được implement trong `TaskController.getCurrentUserOrThrow()` helper method:
```java
private User getCurrentUserOrThrow() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || auth.getName() == null) {
        throw new IllegalStateException("Not authenticated");
    }
    return userService.findByUsername(auth.getName())
           .orElseThrow(() -> new NoSuchElementException("User not found"));
}
```

Method này được gọi trong tất cả các business logic methods để ensure ownership validation. Khi tạo project mới, `ProjectService.createProject()` tự động set current user làm owner:

```java
public Project createProject(String name, String description) {
    User currentUser = getCurrentUserOrThrow();
    Project project = new Project(name, description, currentUser);
    return projectRepository.save(project);
}
```

Authentication state được maintained trong HTTP session bởi Spring Security, và được automatically populated trong `SecurityContext` cho mỗi subsequent request. This approach ensures that user context is available throughout the application without manual session management.

## 3.4. Kiến trúc Giao diện (UI Architecture)

### 3.4.1. Thymeleaf Fragment Architecture

UI architecture được xây dựng dựa trên Thymeleaf fragment pattern để maximize code reusability và maintain consistency. Fragment definitions được tập trung trong `fragments.html` file với hai main fragments:

**Head Fragment** (`th:fragment="head(pageTitle)"`):
- Định nghĩa HTML head structure với meta tags
- Include Tailwind CSS CDN: `<script src="https://cdn.tailwindcss.com"></script>`
- Dynamic title generation: `<title th:text="${pageTitle}">Task Manager</title>`
- Responsive viewport configuration

**Navbar Fragment** (`th:fragment="navbar"`):
- Purple-themed navigation bar với `bg-purple-700 text-white`
- App branding với "TaskManager" logo và SVG icons
- Navigation links cho Tasks và Projects với hover effects
- User authentication section sử dụng Spring Security integration:
  ```html
  <div sec:authorize="isAuthenticated()" class="flex items-center gap-4">
      <span sec:authentication="name" class="text-sm font-medium">User</span>
      <form th:action="@{/logout}" method="post">
          <input type="hidden" th:name="${_csrf.parameterName}" th:value="${_csrf.token}"/>
          <button type="submit" class="bg-white/10 hover:bg-white/20 text-white px-4 py-2 rounded-lg">
              Logout
          </button>
      </form>
  </div>
  ```

Fragment reuse được implement thông qua `th:replace` directive trong các page templates:
```html
<head th:replace="~{fragments :: head('Your Tasks')}"></head>
<div th:replace="~{fragments :: navbar}"></div>
```

### 3.4.2. Dynamic Data Passing to Views

Spring MVC's Model object được sử dụng để pass dynamic data từ controllers đến Thymeleaf views. Trong `TaskController.tasks()` method, multiple attributes được added to model:

**Pagination Data:**
```java
model.addAttribute("tasksPage", tasksPage);
model.addAttribute("page", page);
model.addAttribute("size", size);
model.addAttribute("sort", sortProperty);
model.addAttribute("dir", direction.name().toLowerCase());
```

**Filter State:**
```java
model.addAttribute("q", q == null ? "" : q);
model.addAttribute("projectId", projectId);
model.addAttribute("assigneeId", assigneeId);
```

**Reference Data:**
```java
model.addAttribute("projects", projectService.getProjectsByOwner(currentUser));
model.addAttribute("users", userService.getAllUsers());
```

Trong Thymeleaf templates, dynamic data được accessed thông qua Spring Expression Language (SpEL):
- Pagination metadata: `${tasksPage.totalElements}`, `${tasksPage.number}`, `${tasksPage.totalPages}`
- User information: `sec:authentication="name"` cho current username
- Conditional rendering: `th:if="${tasksPage.totalElements > 0}"`
- Iteration: `th:each="task : ${tasksPage.content}"`

**Advanced Data Binding Examples:**

Priority và Status badges được rendered dynamically với type-safe enum access:
```html
<span th:if="${task.priority == T(com.university.taskmanagement.model.Task.Priority).HIGH}" 
      class="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-red-100 text-red-800">
    HIGH
</span>
```

Pagination links maintain full query parameter state:
```html
<a th:href="@{/tasks(page=${i}, size=${size}, q=${q}, projectId=${projectId != null ? projectId : ''}, 
                    assigneeId=${assigneeId != null ? assigneeId : ''}, sort=${sort}, dir=${dir})}">
```

Flash messages được implement thông qua `RedirectAttributes`:
```java
redirectAttributes.addFlashAttribute("successMessage", "Task created successfully!");
```

Và được displayed trong templates:
```html
<div th:if="${successMessage != null}" class="mb-6 rounded-md bg-green-50 p-4">
    <p class="text-sm font-medium text-green-800" th:text="${successMessage}"></p>
</div>
```

UI architecture này đảm bảo separation of concerns, với controllers handling business logic, Thymeleaf handling presentation logic, và fragments ensuring consistency across all pages. Dynamic data binding mechanism provides rich, interactive user experience while maintaining clean, maintainable code structure.
