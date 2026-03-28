# Task Management Application - User Manual

## 🚀 Getting Started

Welcome to the Task Management application! This guide will help you get started and create your first task successfully.

## 📋 Prerequisites

- You must be registered and logged into the application
- Your MySQL database should be running and accessible

## 🎯 Step-by-Step Guide for Creating Your First Task

### **Step 1: Login to Your Account**
1. Navigate to: `http://localhost:8080/login`
2. Enter your username and password
3. Click **"Sign in"** button

### **Step 2: Create Your First Project (Required!)**
⚠️ **Important**: Every task must belong to a project. You cannot create a task without first creating a project.

1. **Method 1: From the Tasks Dashboard**
   - After logging in, you'll be on the Tasks page (`/tasks`)
   - Click **"View Projects"** button in the top-right corner

2. **Method 2: Direct Navigation**
   - Navigate to: `http://localhost:8080/projects`

3. **Create the Project**
   - Click the **"Create Project"** button (purple button, top-right)
   - Fill in the project details:
     - **Project Name**: Enter a descriptive name (e.g., "My Work Projects")
     - **Description**: Optional - provide a brief description of the project
   - Click **"Create Project"** button

### **Step 3: Create Your First Task**
1. **Navigate to Tasks**
   - From the Projects page, click **"Back to Tasks"** 
   - Or navigate directly to: `http://localhost:8080/tasks`

2. **Start Task Creation**
   - Click the **"Create Task"** button (purple button, top-right corner)
   - Or navigate to: `http://localhost:8080/tasks/new`

3. **Fill in Task Details**
   - **Title**: Enter a descriptive task name (required)
   - **Description**: Optional - provide detailed task information
   - **Due Date**: Select when the task should be completed (required)
   - **Priority**: Choose from HIGH, MEDIUM, or LOW (required)
   - **Status**: Choose from PENDING, IN_PROGRESS, or COMPLETED (required)
   - **Project**: Select the project you just created (required)
   - **Assignee**: Select who should work on this task (required - defaults to you)

4. **Save the Task**
   - Click **"Create Task"** button
   - You'll be redirected back to the Tasks page with a success message

### **Step 4: View and Manage Your Tasks**
1. **View All Tasks**
   - Navigate to: `http://localhost:8080/tasks`
   - Your new task will appear in the task list

2. **Task Features**
   - **Search**: Use the search bar to find tasks by title
   - **Filter**: Filter by Project, Assignee, Priority, or Status
   - **Sort**: Sort tasks by Due Date or Priority
   - **Edit**: Click the **"Edit"** link to modify task details
   - **Delete**: Click the **"Delete"** link to remove a task

## 🎨 Understanding the UI

### **Navigation Bar**
- **TaskManager Logo**: Returns you to the Tasks dashboard
- **Username**: Shows your currently logged-in user
- **Logout**: Signs you out of the application

### **Color-Coded Priority Badges**
- 🔴 **HIGH**: Red badge - urgent tasks
- 🟡 **MEDIUM**: Yellow badge - normal priority
- 🟢 **LOW**: Green badge - low priority

### **Status Badges**
- ⚪ **PENDING**: Gray badge - not started
- 🔵 **IN PROGRESS**: Blue badge - currently being worked on
- 🟢 **COMPLETED**: Green badge - finished

## 🔧 Quick Reference

| Page | URL | Purpose |
|------|-----|---------|
| Login | `/login` | Sign into your account |
| Register | `/register` | Create a new account |
| Tasks Dashboard | `/tasks` | View and manage all tasks |
| Create Task | `/tasks/new` | Add a new task |
| Projects | `/projects` | View and manage projects |
| Create Project | `/projects/new` | Add a new project |

## 💡 Pro Tips

1. **Always create projects first** - Tasks require projects
2. **Use descriptive titles** - Makes searching easier
3. **Set realistic due dates** - Helps with time management
4. **Update task status regularly** - Keeps your dashboard accurate
5. **Use filters** - Quickly find specific tasks

## 🆘 Troubleshooting

**"Project dropdown is empty"**
- Solution: You need to create a project first (see Step 2 above)

**"Can't save task"**
- Solution: Make sure all required fields (Title, Due Date, Priority, Status, Project, Assignee) are filled

**"Page shows 500 error"**
- Solution: Refresh the page or contact your system administrator

## 📞 Need Help?

If you encounter any issues not covered in this manual, please contact your system administrator or check the application logs for detailed error information.

---

**Happy Task Managing! 🎉**
