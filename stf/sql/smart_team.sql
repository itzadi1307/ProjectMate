-- Smart Project Team Formation System Database Script
-- Database: smart_team

CREATE DATABASE IF NOT EXISTS smart_team;
USE smart_team;

-- 1. Students Table
CREATE TABLE IF NOT EXISTS students (
    student_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    department VARCHAR(100) NOT NULL,
    year VARCHAR(50) NOT NULL,
    skills TEXT,
    introduction TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Projects Table
CREATE TABLE IF NOT EXISTS projects (
    project_id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    required_skills TEXT NOT NULL,
    team_size INT NOT NULL DEFAULT 3,
    domain VARCHAR(100) DEFAULT 'General',
    created_by INT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'Recruiting',
    covered_skills TEXT,
    missing_skills TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_projects_created_by FOREIGN KEY (created_by) 
        REFERENCES students(student_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Team Requests Table
CREATE TABLE IF NOT EXISTS team_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    project_id INT NOT NULL,
    student_id INT NOT NULL,
    message TEXT,
    status ENUM('Pending', 'Accepted', 'Rejected') NOT NULL DEFAULT 'Pending',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_requests_project FOREIGN KEY (project_id) 
        REFERENCES projects(project_id) ON DELETE CASCADE,
    CONSTRAINT fk_requests_student FOREIGN KEY (student_id) 
        REFERENCES students(student_id) ON DELETE CASCADE,
    CONSTRAINT uk_project_student UNIQUE (project_id, student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Project Members Table (Tracks Team Formation & Capacity)
CREATE TABLE IF NOT EXISTS project_members (
    member_id INT AUTO_INCREMENT PRIMARY KEY,
    project_id INT NOT NULL,
    student_id INT NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'Member',
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_pm_proj_student UNIQUE (project_id, student_id),
    CONSTRAINT fk_pm_project FOREIGN KEY (project_id) REFERENCES projects(project_id) ON DELETE CASCADE,
    CONSTRAINT fk_pm_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Sample Seed Data (Optional for testing)
-- Password for all sample users: "password123"
INSERT IGNORE INTO students (student_id, name, email, password_hash, department, year, skills, introduction) 
VALUES (1, 'Alice Johnson', 'alice@college.edu', '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918:e837f44a9d', 'Computer Science', '3rd Year', 'Java, MySQL, HTML, CSS, Git', 'Passionate full-stack developer looking for team members.');

INSERT IGNORE INTO students (student_id, name, email, password_hash, department, year, skills, introduction) 
VALUES (2, 'Bob Smith', 'bob@college.edu', '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918:e837f44a9d', 'Information Technology', '3rd Year', 'Java, MySQL, HTML, Python, React', 'Enthusiastic about backend development and database design.');

INSERT IGNORE INTO students (student_id, name, email, password_hash, department, year, skills, introduction) 
VALUES (3, 'Carol Williams', 'carol@college.edu', '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918:e837f44a9d', 'Computer Science', '4th Year', 'Python, Machine Learning, SQL, Data Structures', 'AI enthusiast interested in data-driven projects.');

-- Sample Projects
INSERT IGNORE INTO projects (project_id, title, description, required_skills, team_size, domain, created_by)
VALUES (1, 'Smart Student Portal', 'Building a modern desktop portal for managing team formations and student collaboration.', 'Java, MySQL, HTML, CSS', 4, 'Software Engineering', 1);

INSERT IGNORE INTO projects (project_id, title, description, required_skills, team_size, domain, created_by)
VALUES (2, 'AI Resume Analyzer', 'Developing a machine learning based tool to parse and match resumes with job specs.', 'Python, Machine Learning, SQL', 3, 'Artificial Intelligence', 3);
