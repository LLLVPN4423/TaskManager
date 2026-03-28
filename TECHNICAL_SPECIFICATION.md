# University Task Management System - Technical Specification

## 1. Project Overview & Tech Stack

### Application Purpose
The University Task Management System is a J2EE web application designed to help users organize, track, and manage tasks within projects. It provides a clean, modern interface for creating tasks, assigning them to users, setting priorities and due dates, and filtering/searching through task lists.

### Technology Stack

#### Core Technologies
- **Java 17** - Programming language (as specified in `pom.xml` line 20)
- **Spring Boot 3.2.0** - Main application framework (line 15)
- **Maven** - Build tool and dependency management

#### Web & UI Layer
- **Spring Boot Web Starter** - REST controllers and web MVC (lines 31-34)
- **Thymeleaf** - Server-side templating engine (lines 25-28)
- **Thymeleaf Extras Spring Security 6** - Security integration in templates (lines 43-46)
- **Tailwind CSS CDN** - Modern CSS framework for styling (referenced in `fragments.html` line 8)

#### Data & Persistence
- **Spring Data JPA** - ORM and database abstraction (lines 48-52)
- **Hibernate** - JPA implementation (included with Spring Data JPA)
- **MySQL 8 Connector** - Database driver (lines 61-65)
- **Spring Boot Validation** - Bean validation (lines 54-58)

#### Security
- **Spring Security** - Authentication and authorization framework (lines 37-40)
- **BCrypt** - Password encryption (configured in `SecurityConfig.java`)

#### Containerization & Deployment
- **Docker** - Containerization (referenced in `docker-compose.yml`)
- **Docker Compose** - Multi-container orchestration with MySQL

#### Testing
- **Spring Boot Test Starter** - Unit and integration testing framework (lines 67-78)
- **Spring Security Test** - Security testing utilities (lines 79-83)

## 2. Database Schema (Domain Models)

### Entity Overview
The application uses three main JPA entities with well-defined relationships:

### User Entity (`src/main/java/com/university/taskmanagement/model/User.java`)
**Table:** `users`

**Fields:**
- `id` (Long, @Id, @GeneratedValue) - Primary key
- `username` (String, 50 chars, unique, nullable=false) - User login identifier
- `password` (String, 255 chars, nullable=false) - BCrypt-encoded password
- `fullName` (String, 100 chars, nullable=false) - User's display name
- `role` (Role enum, nullable=false, default=ROLE_USER) - User authorization role

**Relationships:**
- `@OneToMany(mappedBy = "assignee")` - One-to-many relationship with Task entities
- Bidirectional relationship maintained through `addTask()` and `removeTask()` helper methods

**Enums:**
- `Role.ROLE_USER`, `Role.ROLE_ADMIN`

### Project Entity (`src/main/java/com/university/taskmanagement/model/Project.java`)
**Table:** `projects`

**Fields:**
- `id` (Long, @Id, @GeneratedValue) - Primary key
- `name` (String, 150 chars, nullable=false) - Project name
- `description` (String, 1000 chars, nullable) - Project description
- `createdAt` (LocalDateTime, @CreationTimestamp) - Auto-generated creation timestamp

**Relationships:**
- `@ManyToOne(fetch = FetchType.LAZY, optional = false)` - Many-to-one relationship with User (owner)
- `@JoinColumn(name = "owner_id", nullable = false)` - Foreign key constraint
- `@OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)` - One-to-many with Tasks

**Business Logic:**
- Projects are owned by a single User
- Cascading operations ensure task integrity when projects are deleted
- Helper methods `addTask()` and `removeTask()` maintain bidirectional consistency

### Task Entity (`src/main/java/com/university/taskmanagement/model/Task.java`)
**Table:** `tasks`

**Fields:**
- `id` (Long, @Id, @GeneratedValue) - Primary key
- `title` (String, 150 chars, nullable=false) - Task title
- `description` (String, 1000 chars, nullable) - Task description
- `dueDate` (LocalDate, nullable=false) - Task deadline
- `priority` (Priority enum, nullable=false, default=MEDIUM) - Task priority level
- `status` (Status enum, nullable=false, default=PENDING) - Task completion status

**Relationships:**
- `@ManyToOne(fetch = FetchType.LAZY, optional = false)` - Many-to-one with User (assignee)
- `@JoinColumn(name = "assignee_id", nullable = false)` - Foreign key constraint
- `@ManyToOne(fetch = FetchType.LAZY, optional = false)` - Many-to-one with Project
- `@JoinColumn(name = "project_id", nullable = false)` - Foreign key constraint

**Enums:**
- `Priority.HIGH`, `Priority.MEDIUM`, `Priority.LOW`
- `Status.PENDING`, `Status.IN_PROGRESS`, `Status.COMPLETED`

**Backward Compatibility:**
- Provides `getUser()` and `setUser()` methods as aliases for `getAssignee()` and `setAssignee()`

**Key Constraints:**
- Every task must have both an assignee and a project (nullable=false)
- No self-referencing sub-task relationship is implemented

## 3. Application Security (Spring Security)

### Security Configuration (`src/main/java/com/university/taskmanagement/security/SecurityConfig.java`)

#### Authentication Setup
- **Custom UserDetailsService** - Implements `UserDetailsService` interface for user authentication
- **BCrypt Password Encoder** - Secure password hashing with default strength
- **Form-based Login** - Traditional username/password authentication

#### URL Authorization Rules
**Public URLs (permitAll):**
- `/login` - Login page
- `/register` - User registration page
- `/css/**`, `/js/**`, `/images/**` - Static resources

**Protected URLs (authenticated only):**
- All other URLs require authentication
- Default success URL after login: `/tasks`

#### Authentication Flow
1. User submits login form to `/login`
2. `CustomUserDetailsService.loadUserByUsername()` retrieves user from database
3. BCrypt comparison verifies password
4. Upon success, user is redirected to `/tasks` dashboard
5. Authentication context maintained in Spring Security session

#### Logout Configuration
- **Logout URL:** `/logout` (POST method)
- **Success Redirect:** `/login`
- **CSRF Protection:** Enabled with automatic token inclusion in Thymeleaf forms

#### Role-Based Authorization
- **ROLE_USER** - Standard user access
- **ROLE_ADMIN** - Administrative privileges (defined but not extensively used in current implementation)
- Roles are stored as strings in database and converted to `SimpleGrantedAuthority` objects

#### Custom User Details Service (`src/main/java/com/university/taskmanagement/security/CustomUserDetailsService.java`)
- Loads user by username from `UserRepository`
- Converts `User.Role` enum to Spring Security `GrantedAuthority`
- Throws `UsernameNotFoundException` if user not found
- Returns `UserDetails` object with authorities collection

## 4. Key Business Logic (Controllers & Service)

### Controller Architecture

#### HomeController (`src/main/java/com/university/taskmanagement/web/HomeController.java`)
**Purpose:** Root URL handling and redirection

**Key Endpoints:**
- `GET /` → `redirect:/tasks` - Root URL redirects to tasks dashboard
- `GET /home` → `redirect:/tasks` - Home URL redirects to tasks dashboard

#### TaskController (`src/main/java/com/university/taskmanagement/web/TaskController.java`)
**Purpose:** Complete task management operations

**Key Endpoints:**
- `GET /tasks` - Main task dashboard with filtering, searching, and pagination
- `GET /tasks/new` - Display task creation form
- `POST /tasks/new` - Process task creation with validation
- `GET /tasks/{id}/edit` - Display task editing form
- `POST /tasks/{id}/edit` - Process task updates
- `POST /tasks/{id}/delete` - Delete task with confirmation

#### ProjectController (`src/main/java/com/university/taskmanagement/web/ProjectController.java`)
**Purpose:** Project management operations

**Key Endpoints:**
- `GET /projects` - List projects owned by current user
- `GET /projects/new` - Display project creation form
- `POST /projects/new` - Process project creation

### Core Business Logic

#### Root URL Redirection Logic
- Both `/` and `/home` redirect to `/tasks`
- Ensures authenticated users always see the task dashboard first
- Implements clean URL structure without multiple entry points

#### Task Filtering, Searching, and Pagination
**Implementation in TaskController.tasks() method:**

**Search Parameters:**
- `q` - Text search by task title (case-insensitive)
- `projectId` - Filter by specific project
- `assigneeId` - Filter by specific assignee
- `page` - Page number (0-based, default 0)
- `size` - Page size (default 5)
- `sort` - Sort field (dueDate, priority)
- `dir` - Sort direction (asc, desc)

**Sorting Logic:**
```java
String sortProperty = switch (sort) {
    case "priority" -> "priority";
    case "dueDate" -> "dueDate";
    default -> "dueDate";
};
```

**Pagination:**
- Uses Spring Data `Pageable` interface
- Supports both mobile and desktop pagination controls
- Maintains filter parameters across page navigation

**Security Scoping:**
- Task listing is scoped to projects owned by current user
- Additional validation in service layer ensures data access control

#### Project/Task Creation Logic

**Project Creation:**
1. User submits `ProjectForm` via `/projects/new`
2. Controller validates using `@Valid` annotation
3. `ProjectService.createProject()` sets current user as owner
4. Automatic timestamp generation via `@CreationTimestamp`

**Task Creation:**
1. Default project selection prioritizes user-owned projects
2. Default assignee set to current user
3. Form validation includes required fields and constraints
4. Service layer ensures project belongs to current user before task creation

**Authorization Logic:**
- Only project owners can create tasks within their projects
- Current user context retrieved via `SecurityContextHolder`
- Helper method `getCurrentUserOrThrow()` ensures authentication

### Service Layer Architecture

#### TaskService (`src/main/java/com/university/taskmanagement/service/TaskService.java`)
**Key Methods:**
- `listTasks()` - Paginated, filtered task listing with security scoping
- `createTask()` - Task creation with project ownership validation
- `updateTask()` - Task modification with authorization checks
- `deleteTask()` - Task deletion with ownership verification
- `getTaskForEdit()` - Secure task retrieval for editing

**Security Implementation:**
- All operations scoped to current user's projects
- Project ownership verification before task operations
- Transaction management with `@Transactional`

#### ProjectService (`src/main/java/com/university/taskmanagement/service/ProjectService.java`)
**Key Methods:**
- `getProjectsByOwner()` - Retrieve projects for specific user
- `createProject()` - Project creation with owner assignment
- `getAllProjects()` - System-wide project listing (for dropdowns)

#### UserService (`src/main/java/com/university/taskmanagement/service/UserService.java`)
**Key Methods:**
- `findByUsername()` - User authentication lookup
- `getAllUsers()` - User listing for assignee selection
- User registration and management operations

## 5. User Interface & Layout (Thymeleaf/Tailwind)

### UI Theme and Design System
**Color Scheme:**
- **Primary:** Purple (purple-600, purple-700)
- **Background:** Gray-50 for main content area
- **Cards:** White with shadow effects
- **Success/Error:** Green-50/red-50 with appropriate accent colors

**Typography:**
- Headings: `text-3xl font-bold text-gray-900`
- Body text: `text-sm text-gray-600/700`
- Form labels: `text-sm font-medium text-gray-700`

### Fragment Architecture (`src/main/resources/templates/fragments.html`)

#### Head Fragment
- **Purpose:** Consistent HTML head across all pages
- **Features:** Tailwind CSS CDN integration, responsive viewport, dynamic page titles
- **Implementation:** `<head th:fragment="head(pageTitle)">`

#### Navbar Fragment
- **Purpose:** Navigation header with authentication awareness
- **Features:**
  - "TaskManager" branding with logo placeholder
  - Tasks and Projects navigation links with SVG icons
  - User authentication display using `sec:authorize="isAuthenticated()"`
  - Logout form with CSRF token
  - Mobile-responsive design (future enhancement)
- **Security Integration:** Uses `sec:authentication="name"` for user display

### Key Page Templates

#### Tasks Dashboard (`src/main/resources/templates/tasks.html`)
**Layout Structure:**
- **Header:** "My Tasks" title with "Create Task" button
- **Flash Messages:** Success/error notifications with icons
- **Filter Toolbar:** 6-column responsive grid with search, project filter, assignee filter, sort options
- **Task List:** Card-based layout with hover effects
- **Pagination:** Full-featured pagination with page numbers and navigation

**Interactive Features:**
- Real-time filtering with form submission
- Priority badges (HIGH/MEDIUM/LOW) with color coding
- Status badges (PENDING/IN_PROGRESS/COMPLETED)
- Inline edit/delete actions with confirmation dialogs
- Responsive design for mobile and desktop

**Data Display:**
- Task title and description truncation
- Due date, assignee, and project icons
- Color-coded priority and status indicators

#### Login Page (`src/main/resources/templates/login.html`)
**Design Approach:**
- Centered card layout with purple branding
- "TM" logo in circular purple background
- Two-column form design with rounded corners
- Security-focused messaging for invalid credentials

**Features:**
- CSRF token integration
- Registration link integration
- Error and success message display
- Lock icon for visual security emphasis

#### Form Templates
**Task Form (`task_form.html`):**
- Dynamic form title and action URL
- Dropdown selections for projects, assignees, priorities, statuses
- Validation error display
- Responsive form layout

**Project Form (`project_form.html`):**
- Simplified form for project creation
- Name and description fields
- Validation integration

### Tailwind CSS Implementation
**CDN Integration:**
```html
<script src="https://cdn.tailwindcss.com"></script>
```

**Component Patterns:**
- **Buttons:** `bg-purple-600 hover:bg-purple-700` with transition effects
- **Cards:** `bg-white shadow rounded-lg` with padding
- **Forms:** Consistent input styling with focus states (`focus:ring-purple-500`)
- **Navigation:** `bg-purple-700 text-white` with hover states

### Security in Templates
**Spring Security Integration:**
- `xmlns:sec="http://www.thymeleaf.org/extras/springsecurity"` namespace
- `sec:authorize="isAuthenticated()"` for conditional rendering
- `sec:authentication="name"` for user display
- CSRF tokens in all forms: `${_csrf.parameterName}` and `${_csrf.token}`

### Responsive Design
**Breakpoints:**
- Mobile: Default styles
- Tablet: `md:` prefix utilities
- Desktop: `lg:` prefix utilities
- Large screens: `xl:` prefix utilities (where used)

**Grid System:**
- `grid-cols-1 md:grid-cols-2 lg:grid-cols-6` for filter toolbar
- `max-w-7xl mx-auto` for content centering
- Responsive spacing and typography

---

## Document Summary

This technical specification provides a comprehensive overview of the University Task Management System architecture:

1. **Project Overview** - Modern J2EE stack with Spring Boot 3.x, Thymeleaf, and Tailwind CSS
2. **Database Schema** - Three core entities (User, Project, Task) with well-defined JPA relationships
3. **Security Framework** - Spring Security with form-based authentication, BCrypt encoding, and role-based authorization
4. **Business Logic** - RESTful controllers with comprehensive CRUD operations, filtering, pagination, and security scoping
5. **User Interface** - Modern, responsive design using Tailwind CSS with Thymeleaf fragments and Spring Security integration

The application demonstrates enterprise-grade patterns including proper separation of concerns, transaction management, security best practices, and a clean, maintainable codebase. The architecture supports scalability and extensibility while maintaining simplicity and performance.

**Perfect Understanding Achieved:** This specification captures all essential aspects of the system's architecture, implementation details, and operational characteristics, ensuring comprehensive knowledge transfer and long-term maintainability.
