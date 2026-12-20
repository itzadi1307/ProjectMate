import models.Student;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class AuthService {

    private static Student currentStudent = null;

    public static Student getCurrentStudent() {
        return currentStudent;
    }

    public static void setCurrentStudent(Student student) {
        currentStudent = student;
    }

    public static boolean isLoggedIn() {
        return currentStudent != null;
    }

    public static void logout() {
        currentStudent = null;
    }

    /**
     * Registers a new student.
     * Returns the created Student object on success, or throws Exception on failure.
     */
    public static Student register(String name, String email, String password, String department, String year, String skills, String introduction) throws Exception {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Full Name is required.");
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email address is required.");
        }
        if (!email.trim().toLowerCase().matches("^[a-zA-Z0-9._%+-]+@gmail\\.com$")) {
            throw new IllegalArgumentException("Only valid Gmail addresses are allowed (e.g. yourname@gmail.com).");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }
        if (department == null || department.trim().isEmpty()) {
            throw new IllegalArgumentException("Department is required.");
        }
        if (year == null || year.trim().isEmpty()) {
            throw new IllegalArgumentException("Academic Year is required.");
        }
        if (skills != null && !skills.trim().isEmpty()) {
            SkillMatcher.validateSkills(skills);
        }

        String cleanEmail = email.trim().toLowerCase();

        // Check if email already registered
        String checkSql = "SELECT student_id FROM students WHERE LOWER(email) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
            checkStmt.setString(1, cleanEmail);
            try (ResultSet rs = checkStmt.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalArgumentException("An account with this email already exists.");
                }
            }
        }

        // Check if this password is already used by another user
        String checkPassSql = "SELECT password_hash, password FROM students";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement passStmt = conn.prepareStatement(checkPassSql);
             ResultSet passRs = passStmt.executeQuery()) {
            while (passRs.next()) {
                String existingHash = null;
                try { existingHash = passRs.getString("password_hash"); } catch (SQLException ignored) {}
                String existingPlain = null;
                try { existingPlain = passRs.getString("password"); } catch (SQLException ignored) {}

                if ((existingHash != null && !existingHash.isEmpty() && PasswordUtil.verifyPassword(password, existingHash)) ||
                    (existingPlain != null && existingPlain.equals(password))) {
                    throw new IllegalArgumentException("This password is already in use by another account. Please choose a different password.");
                }
            }
        }

        String passwordHash = PasswordUtil.hashPassword(password);

        String insertSql = "INSERT INTO students (name, email, password_hash, department, year, skills, introduction) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement insertStmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            
            insertStmt.setString(1, name.trim());
            insertStmt.setString(2, cleanEmail);
            insertStmt.setString(3, passwordHash);
            insertStmt.setString(4, department.trim());
            insertStmt.setString(5, year.trim());
            insertStmt.setString(6, skills != null ? skills.trim() : "");
            insertStmt.setString(7, introduction != null ? introduction.trim() : "");

            int affectedRows = insertStmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating student failed, no rows affected.");
            }

            try (ResultSet generatedKeys = insertStmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    int studentId = generatedKeys.getInt(1);
                    Student student = new Student(studentId, name.trim(), cleanEmail, passwordHash, department.trim(), year.trim(), skills, introduction);
                    currentStudent = student;
                    return student;
                } else {
                    throw new SQLException("Creating student failed, no ID obtained.");
                }
            }
        }
    }

    /**
     * Authenticates a student with email/studentId and password.
     */
    public static Student login(String emailOrId, String password) throws Exception {
        if (emailOrId == null || emailOrId.trim().isEmpty()) {
            throw new IllegalArgumentException("Email or Student ID is required.");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }

        String input = emailOrId.trim();
        String numericId = input.replaceAll("\\D+", "");
        String sql = "SELECT * FROM students WHERE LOWER(email) = ? OR CAST(student_id AS CHAR) = ? OR CAST(student_id AS CHAR) = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, input.toLowerCase());
            stmt.setString(2, input);
            stmt.setString(3, numericId.isEmpty() ? "-1" : numericId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = null;
                    try { storedHash = rs.getString("password_hash"); } catch (SQLException ignored) {}

                    boolean passwordValid = false;
                    if (storedHash != null && !storedHash.isEmpty()) {
                        passwordValid = PasswordUtil.verifyPassword(password, storedHash);
                    }

                    // Check legacy password column fallback if needed
                    if (!passwordValid) {
                        try {
                            String plainPassword = rs.getString("password");
                            if (plainPassword != null && plainPassword.equals(password)) {
                                passwordValid = true;
                                String newHash = PasswordUtil.hashPassword(password);
                                try (PreparedStatement upStmt = conn.prepareStatement("UPDATE students SET password_hash = ? WHERE student_id = ?")) {
                                    upStmt.setString(1, newHash);
                                    upStmt.setObject(2, rs.getObject("student_id"));
                                    upStmt.executeUpdate();
                                } catch (Exception ignored) {}
                                storedHash = newHash;
                            }
                        } catch (SQLException ignored) {}
                    }

                    if (passwordValid) {
                        int studentId = 0;
                        try {
                            studentId = rs.getInt("student_id");
                        } catch (Exception e) {
                            String sIdStr = rs.getString("student_id");
                            if (sIdStr != null) {
                                String d = sIdStr.replaceAll("\\D+", "");
                                if (!d.isEmpty()) studentId = Integer.parseInt(d);
                            }
                        }

                        String name = rs.getString("name");
                        String email = rs.getString("email");
                        String department = "";
                        try { department = rs.getString("department"); } catch (SQLException ignored) {}
                        String year = "";
                        try { year = rs.getString("year"); } catch (SQLException ignored) {}
                        String skills = "";
                        try { skills = rs.getString("skills"); } catch (SQLException ignored) {}
                        String introduction = "";
                        try { introduction = rs.getString("introduction"); } catch (SQLException ignored) {}

                        Student student = new Student(
                            studentId,
                            name,
                            email,
                            storedHash != null ? storedHash : "",
                            department,
                            year,
                            skills,
                            introduction
                        );
                        currentStudent = student;
                        return student;
                    } else {
                        throw new IllegalArgumentException("Invalid password. Please try again.");
                    }
                } else {
                    throw new IllegalArgumentException("No account found with the provided Email or ID.");
                }
            }
        }
    }
}
