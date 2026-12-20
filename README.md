# ProjectMate — Smart Project Team Formation System

A full-stack web application that helps college students discover projects, form balanced teams, and manage join requests using algorithmic skill matching, skill-gap detection, and team capacity controls.

Built with a **pure Java SE HTTP server**, **MySQL**, and a **vanilla HTML/CSS/JavaScript** frontend—no heavyweight backend frameworks required.

## Features

- **Authentication & Profiles**
  - Student registration, login (by email or student ID), profile editing, and password reset
  - Salted SHA-256 password hashing (`PasswordUtil`)
- **Project Discovery & Management**
  - Create projects with required skills, domain, description, and target team size
  - Track project status (`Recruiting` / full), covered skills, and missing skills
  - View team member rosters for each project
- **Skill Matching & Gap Detection**
  - Recognizes and validates common technologies across languages, web/backend frameworks, databases, cloud/DevOps, AI/ML, mobile/IoT, and cybersecurity/blockchain (`SkillMatcher`)
  - Computes match scores for applicants and tracks which required skills are covered vs. missing
- **Team Join Requests**
  - Submit join requests with a message
  - Project creators can review incoming requests (with applicant match score and profile details) and accept or reject them
  - Automatic team membership and capacity enforcement via `project_members`
- **Dashboard Stats**
  - Live counts for available projects, joined/created projects, pending incoming requests, and accepted outgoing requests

## Tech Stack

- **Backend:** Java SE (`com.sun.net.httpserver.HttpServer`), JDBC
- **Database:** MySQL (`smart_team` database) with MySQL Connector/J (`stf/lib/mysql-connector-j.jar`)
- **Frontend:** HTML5, CSS3, Vanilla JavaScript (`index.html`, `styles.css`, `app.js`)

## Project Structure

```text
ProjectMate/
├── BackendServer.java          # Embedded HTTP server & REST API endpoints
├── index.html                  # Frontend UI
├── styles.css                  # Application styling
├── app.js                      # Client-side logic & API integration
├── run_web_server.bat          # Windows script to compile and start the server
└── stf/
    ├── lib/
    │   └── mysql-connector-j.jar
    ├── sql/
    │   └── smart_team.sql      # Database schema & sample seed data
    └── src/
        ├── AuthService.java
        ├── CredentialStorage.java
        ├── DBConnection.java
        ├── PasswordUtil.java
        ├── ProjectService.java
        ├── RequestService.java
        ├── ResetPassword.java
        ├── SkillMatcher.java
        ├── StudentService.java
        ├── TestRunner.java
        ├── VerifySystem.java
        └── models/
            ├── MatchResult.java
            ├── Project.java
            ├── Student.java
            └── TeamRequest.java
```

## Prerequisites

- **JDK** (Java 8+ recommended) installed and available in `PATH` (`javac`, `java`)
- **MySQL Server** running on `localhost:3306`

## Setup & Running Locally

1. **Initialize the MySQL database**

   Run the SQL schema script to create the `smart_team` database, tables, and optional sample seed data:

   ```sql
   mysql -u root -p < stf/sql/smart_team.sql
   ```

   Sample accounts created by the seed script (password for all: `password123`):
   - `alice@college.edu`
   - `bob@college.edu`
   - `carol@college.edu`

2. **Check database credentials**

   By default, `stf/src/DBConnection.java` connects to:
   - URL: `jdbc:mysql://localhost:3306/smart_team`
   - User: `root`
   - Password: `root` (automatically falls back to empty password `""` if `root` is denied)

   Update `DBConnection.java` if your MySQL instance uses different credentials.

3. **Compile and start the server**

   - **Windows (one-click):** Run `run_web_server.bat`. It compiles the Java backend, starts the server on `http://localhost:8080` (falling back to ports `8080`–`8089` if busy), and opens your browser.
   - **Manual:**
     ```bash
     javac -cp ".;stf/lib/mysql-connector-j.jar;stf/src" -d . BackendServer.java stf/src/*.java stf/src/models/*.java
     java -cp ".;stf/lib/mysql-connector-j.jar;stf/src;stf/bin" BackendServer
     ```
     *(On macOS/Linux, replace `;` with `:` in the `-cp` argument.)*

4. Open **http://localhost:8080** in your browser.

## REST API Endpoints

| Endpoint | Methods | Description |
| :--- | :--- | :--- |
| `/api/auth/login` | `POST` | Authenticate a student by email/ID and password |
| `/api/auth/register` | `POST` | Register a new student account |
| `/api/auth/profile` | `GET`, `PUT` | Retrieve or update a student profile |
| `/api/auth/reset-password` | `POST` | Reset a student's password by email |
| `/api/projects` | `GET`, `POST` | List all projects or create a new project |
| `/api/projects/members` | `GET` | Get the member roster for a project (`?projectId=`) |
| `/api/requests` | `GET`, `POST`, `PUT` | List incoming/outgoing requests, submit a request, or accept/reject |
| `/api/stats` | `GET` | Fetch dashboard summary stats (`?studentId=`) |

## License

This project is intended for educational and academic collaboration purposes.
