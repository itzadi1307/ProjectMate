import models.Project;
import models.Student;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ProjectService {

    static {
        try (Connection conn = DBConnection.getConnection()) {
            ensureDatabaseSchema(conn);
        } catch (Exception e) {
            // Suppress during initial startup
        }
    }

    /**
     * Ensures database schema supports team capacity, members, and skill coverage.
     */
    public static void ensureDatabaseSchema(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            // 1. Create project_members table if not present
            stmt.executeUpdate(
                "CREATE TABLE IF NOT EXISTS project_members (" +
                "  member_id INT AUTO_INCREMENT PRIMARY KEY," +
                "  project_id INT NOT NULL," +
                "  student_id INT NOT NULL," +
                "  role VARCHAR(50) NOT NULL DEFAULT 'Member'," +
                "  joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "  CONSTRAINT uk_pm_proj_student UNIQUE (project_id, student_id)," +
                "  CONSTRAINT fk_pm_project FOREIGN KEY (project_id) REFERENCES projects(project_id) ON DELETE CASCADE," +
                "  CONSTRAINT fk_pm_student FOREIGN KEY (student_id) REFERENCES students(student_id) ON DELETE CASCADE" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
            );

            // 2. Ensure columns in projects table
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getColumns(null, null, "projects", "status")) {
                if (!rs.next()) {
                    stmt.executeUpdate("ALTER TABLE projects ADD COLUMN status VARCHAR(50) NOT NULL DEFAULT 'Recruiting'");
                }
            }
            try (ResultSet rs = meta.getColumns(null, null, "projects", "covered_skills")) {
                if (!rs.next()) {
                    stmt.executeUpdate("ALTER TABLE projects ADD COLUMN covered_skills TEXT");
                }
            }
            try (ResultSet rs = meta.getColumns(null, null, "projects", "missing_skills")) {
                if (!rs.next()) {
                    stmt.executeUpdate("ALTER TABLE projects ADD COLUMN missing_skills TEXT");
                }
            }

            // 3. Ensure creators of all projects are registered as team members
            stmt.executeUpdate(
                "INSERT IGNORE INTO project_members (project_id, student_id, role) " +
                "SELECT project_id, created_by, 'Creator' FROM projects"
            );
        } catch (Exception e) {
            System.err.println("Database schema setup notice: " + e.getMessage());
        }
    }

    public static Project createProject(String title, String description, String requiredSkills, int teamSize, String domain, int creatorId) throws Exception {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Project Title is required.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Project Description is required.");
        }
        if (requiredSkills == null || requiredSkills.trim().isEmpty()) {
            throw new IllegalArgumentException("Required Skills are required.");
        }
        SkillMatcher.validateSkills(requiredSkills);
        if (teamSize <= 1) {
            throw new IllegalArgumentException("Desired Team Size must be at least 2.");
        }

        // Get creator skills to determine initial coverage and creator skill gap
        Student creator = StudentService.getStudentById(creatorId);
        String creatorSkills = (creator != null && creator.getSkills() != null) ? creator.getSkills() : "";
        List<String> coveredList = SkillMatcher.calculateCoveredSkills(requiredSkills, List.of(creatorSkills));
        List<String> gapList = SkillMatcher.detectCreatorSkillGap(creatorSkills, requiredSkills);

        String coveredStr = String.join(", ", coveredList);
        String gapStr = String.join(", ", gapList);

        String sql = "INSERT INTO projects (title, description, required_skills, team_size, domain, created_by, status, covered_skills, missing_skills) " +
                     "VALUES (?, ?, ?, ?, ?, ?, 'Recruiting', ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, title.trim());
            stmt.setString(2, description.trim());
            stmt.setString(3, requiredSkills.trim());
            stmt.setInt(4, teamSize);
            stmt.setString(5, (domain != null && !domain.trim().isEmpty()) ? domain.trim() : "General");
            stmt.setInt(6, creatorId);
            stmt.setString(7, coveredStr);
            stmt.setString(8, gapStr);

            int affected = stmt.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Creating project failed, no rows affected.");
            }

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int projId = rs.getInt(1);
                    // Add creator to project_members table (Creator counts as 1 member)
                    addTeamMember(projId, creatorId, "Creator");
                    return getProjectById(projId);
                } else {
                    throw new SQLException("Creating project failed, no ID obtained.");
                }
            }
        }
    }

    public static List<Project> getAllProjects() throws Exception {
        List<Project> list = new ArrayList<>();
        String sql = "SELECT p.*, s.name AS creator_name, s.skills AS creator_skills, " +
                     "(SELECT COUNT(*) FROM project_members pm WHERE pm.project_id = p.project_id) AS member_count " +
                     "FROM projects p " +
                     "JOIN students s ON p.created_by = s.student_id " +
                     "ORDER BY p.created_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                Project p = mapResultSetToProject(rs);
                list.add(p);
            }
        }
        return list;
    }

    public static List<Project> getProjectsByCreator(int creatorId) throws Exception {
        List<Project> list = new ArrayList<>();
        String sql = "SELECT p.*, s.name AS creator_name, s.skills AS creator_skills, " +
                     "(SELECT COUNT(*) FROM project_members pm WHERE pm.project_id = p.project_id) AS member_count " +
                     "FROM projects p " +
                     "JOIN students s ON p.created_by = s.student_id " +
                     "WHERE p.created_by = ? " +
                     "ORDER BY p.created_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, creatorId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Project p = mapResultSetToProject(rs);
                    list.add(p);
                }
            }
        }
        return list;
    }

    public static Project getProjectById(int projectId) throws Exception {
        String sql = "SELECT p.*, s.name AS creator_name, s.skills AS creator_skills, " +
                     "(SELECT COUNT(*) FROM project_members pm WHERE pm.project_id = p.project_id) AS member_count " +
                     "FROM projects p " +
                     "JOIN students s ON p.created_by = s.student_id " +
                     "WHERE p.project_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToProject(rs);
                }
            }
        }
        return null;
    }

    public static void editProject(int projectId, String title, String description, String requiredSkills, int teamSize, String domain, int currentStudentId) throws Exception {
        Project existing = getProjectById(projectId);
        if (existing == null) {
            throw new IllegalArgumentException("Project not found.");
        }
        if (existing.getCreatedBy() != currentStudentId) {
            throw new SecurityException("Unauthorized: You are not the creator of this project.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title is required.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Description is required.");
        }
        if (requiredSkills == null || requiredSkills.trim().isEmpty()) {
            throw new IllegalArgumentException("Required Skills are required.");
        }
        SkillMatcher.validateSkills(requiredSkills);
        if (teamSize <= 1) {
            throw new IllegalArgumentException("Team size must be at least 2.");
        }

        int currentMembers = getTeamMemberCount(projectId);
        if (teamSize < currentMembers) {
            throw new IllegalArgumentException("Desired team size cannot be smaller than the current number of team members (" + currentMembers + ").");
        }

        String sql = "UPDATE projects SET title = ?, description = ?, required_skills = ?, team_size = ?, domain = ? WHERE project_id = ? AND created_by = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, title.trim());
            stmt.setString(2, description.trim());
            stmt.setString(3, requiredSkills.trim());
            stmt.setInt(4, teamSize);
            stmt.setString(5, (domain != null && !domain.trim().isEmpty()) ? domain.trim() : "General");
            stmt.setInt(6, projectId);
            stmt.setInt(7, currentStudentId);

            int rows = stmt.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Failed to update project. Verify ownership.");
            }
        }

        // Recalculate skill coverage with updated required skills
        recalculateProjectCoverageAndCapacity(projectId);
    }

    public static void deleteProject(int projectId, int currentStudentId) throws Exception {
        Project existing = getProjectById(projectId);
        if (existing == null) {
            throw new IllegalArgumentException("Project not found.");
        }
        if (existing.getCreatedBy() != currentStudentId) {
            throw new SecurityException("Unauthorized: You do not have permission to delete this project.");
        }

        String sql = "DELETE FROM projects WHERE project_id = ? AND created_by = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            stmt.setInt(2, currentStudentId);
            int rows = stmt.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Failed to delete project.");
            }
        }
    }

    public static List<Project> searchAndFilterProjects(String searchKeyword, String skillFilter, String domainFilter) throws Exception {
        List<Project> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT p.*, s.name AS creator_name, s.skills AS creator_skills, " +
            "(SELECT COUNT(*) FROM project_members pm WHERE pm.project_id = p.project_id) AS member_count " +
            "FROM projects p " +
            "JOIN students s ON p.created_by = s.student_id WHERE 1=1 "
        );

        List<Object> params = new ArrayList<>();

        if (searchKeyword != null && !searchKeyword.trim().isEmpty()) {
            // Split by commas, whitespace, and hyphens so "gps,iot", "ai based", etc. match
            String[] words = searchKeyword.trim().toLowerCase().split("[,\\s\\-]+");
            for (String word : words) {
                if (!word.isEmpty()) {
                    // Each word must appear in title, description, domain, OR required_skills
                    sql.append("AND (LOWER(p.title) LIKE ? OR LOWER(p.description) LIKE ? OR LOWER(p.domain) LIKE ? OR LOWER(p.required_skills) LIKE ?) ");
                    String term = "%" + word + "%";
                    params.add(term);
                    params.add(term);
                    params.add(term);
                    params.add(term);
                }
            }
        }

        if (domainFilter != null && !domainFilter.trim().isEmpty() && !domainFilter.equalsIgnoreCase("All")) {
            sql.append("AND LOWER(p.domain) = ? ");
            params.add(domainFilter.trim().toLowerCase());
        }

        sql.append("ORDER BY p.created_at DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToProject(rs));
                }
            }
        }
        return list;
    }

    /**
     * Adds a student to project_members and updates coverage/capacity.
     */
    public static void addTeamMember(int projectId, int studentId, String role) throws Exception {
        String sql = "INSERT IGNORE INTO project_members (project_id, student_id, role) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            stmt.setInt(2, studentId);
            stmt.setString(3, role != null ? role : "Member");
            stmt.executeUpdate();
        }
        recalculateProjectCoverageAndCapacity(projectId);
    }

    /**
     * Gets the total member count for a project. Creator always counts as at least 1 member.
     */
    public static int getTeamMemberCount(int projectId) throws Exception {
        String sql = "SELECT COUNT(*) FROM project_members WHERE project_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Math.max(1, rs.getInt(1));
                }
            }
        }
        return 1;
    }

    /**
     * Checks if a student is already a team member or accepted collaborator for a project.
     */
    public static boolean isStudentTeamMember(int projectId, int studentId) {
        String sql = "SELECT COUNT(*) FROM project_members WHERE project_id = ? AND student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            stmt.setInt(2, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (Exception e) {}
        return false;
    }

    /**
     * Retrieves all team members for a project.
     */
    public static List<Student> getProjectTeamMembers(int projectId) throws Exception {
        List<Student> list = new ArrayList<>();
        String sql = "SELECT s.*, pm.role, pm.joined_at FROM project_members pm " +
                     "JOIN students s ON pm.student_id = s.student_id " +
                     "WHERE pm.project_id = ? " +
                     "ORDER BY CASE WHEN pm.role = 'Creator' THEN 0 ELSE 1 END, pm.joined_at ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Student s = new Student(
                        rs.getInt("student_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("department"),
                        rs.getString("year"),
                        rs.getString("skills"),
                        rs.getString("introduction")
                    );
                    list.add(s);
                }
            }
        }
        return list;
    }

    /**
     * 3. Automatic Skill Coverage & 4. Team Capacity:
     * Recalculates covered skills, remaining skills, and marks status as 'Team Formed' if capacity reached.
     */
    public static void recalculateProjectCoverageAndCapacity(int projectId) throws Exception {
        Project p = getProjectById(projectId);
        if (p == null) return;

        // Ensure creator is in project_members
        String insertCreatorSql = "INSERT IGNORE INTO project_members (project_id, student_id, role) VALUES (?, ?, 'Creator')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(insertCreatorSql)) {
            stmt.setInt(1, projectId);
            stmt.setInt(2, p.getCreatedBy());
            stmt.executeUpdate();
        }

        // Fetch all member skills
        List<String> memberSkillsList = new ArrayList<>();
        String query = "SELECT s.skills FROM project_members pm " +
                       "JOIN students s ON pm.student_id = s.student_id " +
                       "WHERE pm.project_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, projectId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String sk = rs.getString("skills");
                    if (sk != null && !sk.trim().isEmpty()) {
                        memberSkillsList.add(sk);
                    }
                }
            }
        }

        // Calculate covered and remaining skills
        List<String> covered = SkillMatcher.calculateCoveredSkills(p.getRequiredSkills(), memberSkillsList);
        List<String> remaining = SkillMatcher.calculateRemainingSkills(p.getRequiredSkills(), memberSkillsList);

        String coveredStr = String.join(", ", covered);
        String remainingStr = String.join(", ", remaining);

        int currentCount = getTeamMemberCount(projectId);
        String newStatus = (currentCount >= p.getTeamSize()) ? "Team Formed" : "Recruiting";

        String updateSql = "UPDATE projects SET status = ?, covered_skills = ?, missing_skills = ? WHERE project_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(updateSql)) {
            stmt.setString(1, newStatus);
            stmt.setString(2, coveredStr);
            stmt.setString(3, remainingStr);
            stmt.setInt(4, projectId);
            stmt.executeUpdate();
        }
    }

    private static Project mapResultSetToProject(ResultSet rs) throws SQLException {
        Project p = new Project(
            rs.getInt("project_id"),
            rs.getString("title"),
            rs.getString("description"),
            rs.getString("required_skills"),
            rs.getInt("team_size"),
            rs.getString("domain"),
            rs.getInt("created_by")
        );
        p.setCreatorName(rs.getString("creator_name"));

        try {
            p.setCreatorSkills(rs.getString("creator_skills"));
        } catch (SQLException ignored) {}

        try {
            String st = rs.getString("status");
            if (st != null && !st.trim().isEmpty()) {
                p.setStatus(st);
            }
        } catch (SQLException ignored) {}

        try {
            p.setCoveredSkills(rs.getString("covered_skills"));
        } catch (SQLException ignored) {}

        try {
            p.setMissingSkills(rs.getString("missing_skills"));
        } catch (SQLException ignored) {}

        try {
            p.setCreatedAt(rs.getTimestamp("created_at"));
        } catch (SQLException ignored) {}

        try {
            int mCount = rs.getInt("member_count");
            p.setCurrentMemberCount(Math.max(1, mCount));
        } catch (SQLException ignored) {
            p.setCurrentMemberCount(1);
        }

        // Fallback: If covered_skills is empty in DB, compute from creator skills
        if (p.getCoveredSkills().isEmpty() && p.getCreatorSkills() != null && !p.getCreatorSkills().isEmpty()) {
            List<String> cov = SkillMatcher.calculateCoveredSkills(p.getRequiredSkills(), List.of(p.getCreatorSkills()));
            p.setCoveredSkills(String.join(", ", cov));
        }

        // Fallback: If missing_skills is empty in DB, compute creator skill gap
        if (p.getMissingSkills().isEmpty() && p.getRequiredSkills() != null) {
            List<String> gap = SkillMatcher.detectCreatorSkillGap(p.getCreatorSkills(), p.getRequiredSkills());
            p.setMissingSkills(String.join(", ", gap));
        }

        // If member count reached team size, enforce "Team Formed"
        if (p.getCurrentMemberCount() >= p.getTeamSize()) {
            p.setStatus("Team Formed");
        }

        return p;
    }
}
