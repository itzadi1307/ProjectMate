import models.Student;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class StudentService {

    public static Student updateProfile(int studentId, String name, String email, String department, String year, String skills, String introduction) throws Exception {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        if (email == null || email.trim().isEmpty() || !email.contains("@")) {
            throw new IllegalArgumentException("Valid Email is required.");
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

        // Ensure email uniqueness if email changed
        String checkSql = "SELECT student_id FROM students WHERE LOWER(email) = ? AND student_id != ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
            checkStmt.setString(1, cleanEmail);
            checkStmt.setInt(2, studentId);
            try (ResultSet rs = checkStmt.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalArgumentException("Email is already taken by another student.");
                }
            }
        }

        String updateSql = "UPDATE students SET name = ?, email = ?, department = ?, year = ?, skills = ?, introduction = ? WHERE student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(updateSql)) {
            
            stmt.setString(1, name.trim());
            stmt.setString(2, cleanEmail);
            stmt.setString(3, department.trim());
            stmt.setString(4, year.trim());
            stmt.setString(5, skills != null ? skills.trim() : "");
            stmt.setString(6, introduction != null ? introduction.trim() : "");
            stmt.setInt(7, studentId);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                Student updated = getStudentById(studentId);
                if (AuthService.getCurrentStudent() != null && AuthService.getCurrentStudent().getStudentId() == studentId) {
                    AuthService.setCurrentStudent(updated);
                }
                return updated;
            } else {
                throw new SQLException("Failed to update profile.");
            }
        }
    }

    public static Student getStudentById(int studentId) throws Exception {
        String sql = "SELECT * FROM students WHERE student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new Student(
                        rs.getInt("student_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getString("department"),
                        rs.getString("year"),
                        rs.getString("skills"),
                        rs.getString("introduction")
                    );
                }
            }
        }
        return null;
    }
}
