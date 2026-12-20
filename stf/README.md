# Smart Project Team Formation System

A modern, SaaS-inspired desktop application built with Java Swing and MySQL JDBC for managing college project teams, evaluating student skill compatibility, and streamlining join requests.

---

## 💡 Key Features

- **Modern SaaS Dashboard UI**: Designed with clean typography, soft light theme background (`#F8FAFC`), white card panels with rounded corners, dark navy headers, indigo accents, and interactive badges.
- **Rule-Based Skill Matching Engine**:
  - Formula: $\text{Match Percentage} = \left(\frac{\text{Matching Required Skills}}{\text{Total Required Skills}}\right) \times 100$
  - Case-insensitive, trimmed, exact full-word skill comparison.
  - Highlights matching skills and missing skills.
  - Configurable minimum eligibility threshold (50%).
- **Student Authentication & Profile Management**:
  - Registration with input validation.
  - Secure salted password hashing (`SHA-256` with random salt).
  - Profile management with skill tags preview.
- **Project Lifecycle Management**:
  - Publish projects with required skills, desired team size, and domain.
  - Search by project title and filter by domain or skill.
  - Edit/Delete projects owned by the student.
- **Team Request & Decision Workflow**:
  - Submit join requests with custom messages.
  - Prevents requests below the 50% match threshold.
  - Project creators can review incoming requests with skill breakdowns and Accept or Reject applicants.
  - Requester tracking screen to monitor status (`Pending`, `Accepted`, `Rejected`).
- **Non-Blocking Async Operations**: Utilizes `SwingWorker` for responsive database interaction.

---

## 📁 Project Structure

```
stf/
├── src/
│   ├── models/
│   │   ├── Student.java
│   │   ├── Project.java
│   │   ├── TeamRequest.java
│   │   └── MatchResult.java
│   ├── Main.java
│   ├── DBConnection.java
│   ├── PasswordUtil.java
│   ├── SkillMatcher.java
│   ├── AuthService.java
│   ├── StudentService.java
│   ├── ProjectService.java
│   ├── RequestService.java
│   ├── UITheme.java
│   ├── LoginView.java
│   ├── RegisterView.java
│   ├── DashboardView.java
│   ├── DashboardOverviewPanel.java
│   ├── ProfilePanel.java
│   ├── CreateProjectPanel.java
│   ├── BrowseProjectsPanel.java
│   ├── MyProjectsPanel.java
│   ├── TeamRequestsPanel.java
│   └── MyRequestsPanel.java
├── sql/
│   └── smart_team.sql
├── lib/
│   └── mysql-connector-j.jar
└── README.md
```

---

## 🛠️ Prerequisites & Setup

### 1. Requirements
- **Java Development Kit (JDK 17 or higher)**
- **MySQL Database Server (v8.0+ / 26.x)**
- **Visual Studio Code / Terminal on Windows**

### 2. Database Initialization
Run the provided SQL script to initialize the `smart_team` database and sample seed data:

```powershell
Get-Content "sql/smart_team.sql" -Raw | mysql -u root
```

*Or via MySQL Command Line Client:*
```sql
SOURCE sql/smart_team.sql;
```

---

## 🚀 Compilation & Running Instructions

### Step 1: Compile Java Source Files
Open a PowerShell / Command Prompt terminal in the project root directory and execute:

```powershell
javac -cp "lib/mysql-connector-j.jar" -d bin src/*.java src/models/*.java
```

### Step 2: Run the Application
Launch the application shell:

```powershell
java -cp "bin;lib/mysql-connector-j.jar" Main
```

---

## 🧪 Demonstration Workflow

Follow these steps to demonstrate the end-to-end functionality:

1. **Register Student A**:
   - Open app $\rightarrow$ Click **"Create New Student Account"**.
   - Name: `Alice Johnson`, Email: `alice@college.edu`, Password: `password123`.
   - Skills: `Java, MySQL, HTML, CSS, Git`.
   - Click **Register & Continue**.

2. **Create a Project (Student A)**:
   - Navigate to **"Create Project"** in the sidebar.
   - Title: `Smart Student Portal`, Description: `Building a desktop portal for team formation.`.
   - Required Skills: `Java, MySQL, HTML, CSS`.
   - Team Size: `4`, Domain: `Software Engineering`.
   - Click **Publish Project**.

3. **Register / Log in as Student B**:
   - Log out $\rightarrow$ Click **"Create New Student Account"**.
   - Name: `Bob Smith`, Email: `bob@college.edu`, Password: `password123`.
   - Skills: `Java, MySQL, HTML, Python`.
   - Click **Register**.

4. **Browse Projects & Check Skill Match (Student B)**:
   - Navigate to **"Browse Projects"**.
   - Observe the `Smart Student Portal` card.
   - **Match Percentage**: Displayed as **75%** ($\frac{3}{4}$ skills: `Java`, `MySQL`, `HTML`).
   - Click **"Request to Join"** $\rightarrow$ Enter message $\rightarrow$ Click **"Submit Join Request"**.

5. **Creator Decision (Student A)**:
   - Log out $\rightarrow$ Log in as `alice@college.edu`.
   - Navigate to **"Team Requests"**.
   - View Bob's incoming request showing **75% match score**.
   - Click **"Accept Request"** $\rightarrow$ Confirm.

6. **Track Request Status (Student B)**:
   - Log out $\rightarrow$ Log in as `bob@college.edu`.
   - Navigate to **"My Requests"**.
   - Verify the request status is now **ACCEPTED**.

---

## 🔧 Troubleshooting

- **`Can't connect to MySQL server on 'localhost:3306'`**:
  Ensure your MySQL Windows Service (`mysqld`) is running on port `3306`.
- **`ClassNotFoundException: com.mysql.cj.jdbc.Driver`**:
  Verify `-cp "lib/mysql-connector-j.jar"` is included in your compile and run commands.
- **`Access denied for user 'root'@'localhost'`**:
  If your MySQL root password is not empty, update credentials in `DBConnection.java` using `DBConnection.setCredentials("root", "your_password");`.
