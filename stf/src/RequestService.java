import models.MatchResult;
import models.Project;
import models.Student;
import models.TeamRequest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RequestService {

    public static TeamRequest submitRequest(int projectId, int studentId, String message) throws Exception {
        Project project = ProjectService.getProjectById(projectId);
        if (project == null) {
            throw new IllegalArgumentException("Target project not found.");
        }

        if (project.getCreatedBy() == studentId) {
            throw new IllegalArgumentException("You cannot request to join your own project.");
        }

        if (project.isTeamFull()) {
            throw new IllegalStateException("Cannot submit request: Team has reached full capacity (Team Formed — Team Full).");
        }

        if (hasStudentRequested(projectId, studentId)) {
            throw new IllegalArgumentException("You have already submitted a request for this project.");
        }

        Student student = StudentService.getStudentById(studentId);
        if (student == null) {
            throw new IllegalArgumentException("Student record not found.");
        }

        // Revalidate eligibility
        MatchResult matchResult = SkillMatcher.calculateMatch(student.getSkills(), project.getRequiredSkills());
        if (!matchResult.isEligible()) {
            throw new IllegalArgumentException(
                String.format("Ineligible: Skill match is %.1f%%, which is below the minimum required threshold of %.0f%%.",
                    matchResult.getPercentage(), SkillMatcher.DEFAULT_MIN_THRESHOLD)
            );
        }

        String sql = "INSERT INTO team_requests (project_id, student_id, message, status) VALUES (?, ?, ?, 'Pending')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, projectId);
            stmt.setInt(2, studentId);
            stmt.setString(3, message != null ? message.trim() : "");

            int affected = stmt.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Failed to submit request.");
            }

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    int reqId = keys.getInt(1);
                    TeamRequest req = new TeamRequest(reqId, projectId, studentId, message, "Pending");
                    req.setMatchPercentage(matchResult.getPercentage());
                    return req;
                }
            }
        }
        return null;
    }

    public static boolean hasStudentRequested(int projectId, int studentId) throws Exception {
        String sql = "SELECT request_id FROM team_requests WHERE project_id = ? AND student_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            stmt.setInt(2, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public static List<TeamRequest> getIncomingRequestsForCreator(int creatorStudentId) throws Exception {
        List<TeamRequest> list = new ArrayList<>();
        String sql = "SELECT tr.*, p.title AS project_title, p.required_skills AS project_skills, " +
                     "s.name AS student_name, s.skills AS student_skills, s.department AS student_department, s.year AS student_year " +
                     "FROM team_requests tr " +
                     "JOIN projects p ON tr.project_id = p.project_id " +
                     "JOIN students s ON tr.student_id = s.student_id " +
                     "WHERE p.created_by = ? " +
                     "ORDER BY tr.created_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, creatorStudentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    TeamRequest req = mapResultSetToTeamRequest(rs);
                    list.add(req);
                }
            }
        }
        return list;
    }

    public static List<TeamRequest> getMySubmittedRequests(int studentId) throws Exception {
        List<TeamRequest> list = new ArrayList<>();
        String sql = "SELECT tr.*, p.title AS project_title, p.required_skills AS project_skills, " +
                     "creator.name AS creator_name, " +
                     "s.name AS student_name, s.skills AS student_skills " +
                     "FROM team_requests tr " +
                     "JOIN projects p ON tr.project_id = p.project_id " +
                     "JOIN students creator ON p.created_by = creator.student_id " +
                     "JOIN students s ON tr.student_id = s.student_id " +
                     "WHERE tr.student_id = ? " +
                     "ORDER BY tr.created_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    TeamRequest req = mapResultSetToTeamRequest(rs);
                    req.setProjectCreatorName(rs.getString("creator_name"));
                    list.add(req);
                }
            }
        }
        return list;
    }

    public static void updateRequestStatus(int requestId, String newStatus, int currentStudentId) throws Exception {
        if (!newStatus.equalsIgnoreCase("Accepted") && !newStatus.equalsIgnoreCase("Rejected")) {
            throw new IllegalArgumentException("Invalid request status.");
        }

        String checkSql = "SELECT tr.*, p.created_by, p.required_skills, s.skills AS student_skills " +
                          "FROM team_requests tr " +
                          "JOIN projects p ON tr.project_id = p.project_id " +
                          "JOIN students s ON tr.student_id = s.student_id " +
                          "WHERE tr.request_id = ?";

        int targetProjectId = -1;
        int applicantStudentId = -1;
        int ownerId = -1;
        String currentStatus = "";
        String projectRequiredSkills = "";
        String studentSkills = "";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(checkSql)) {
            stmt.setInt(1, requestId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    targetProjectId = rs.getInt("project_id");
                    applicantStudentId = rs.getInt("student_id");
                    ownerId = rs.getInt("created_by");
                    currentStatus = rs.getString("status");
                    projectRequiredSkills = rs.getString("required_skills");
                    studentSkills = rs.getString("student_skills");
                } else {
                    throw new IllegalArgumentException("Request not found.");
                }
            }
        }

        if (ownerId != currentStudentId) {
            throw new SecurityException("Unauthorized: Only the project creator can accept or reject requests.");
        }

        if (!currentStatus.equalsIgnoreCase("Pending")) {
            throw new IllegalStateException("Only requests with 'Pending' status can be processed.");
        }

        // 4. & 5. Team Capacity & Request Validation when status is being set to Accepted
        if (newStatus.equalsIgnoreCase("Accepted")) {
            Project project = ProjectService.getProjectById(targetProjectId);
            if (project == null) {
                throw new IllegalArgumentException("Target project not found.");
            }

            int currentMemberCount = ProjectService.getTeamMemberCount(targetProjectId);
            if (currentMemberCount >= project.getTeamSize() || project.isTeamFull()) {
                throw new IllegalStateException("Cannot accept request: Team has reached full capacity (" +
                    project.getTeamSize() + " members). Team Formed — Team Full.");
            }

            MatchResult matchResult = SkillMatcher.calculateMatch(studentSkills, projectRequiredSkills);
            if (!matchResult.isEligible()) {
                throw new IllegalStateException(
                    String.format("Cannot accept request: Student's current skill match is %.1f%%, which is below the minimum threshold of %.0f%%.",
                        matchResult.getPercentage(), SkillMatcher.DEFAULT_MIN_THRESHOLD)
                );
            }
        }

        String updateSql = "UPDATE team_requests SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE request_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(updateSql)) {
            stmt.setString(1, newStatus);
            stmt.setInt(2, requestId);
            int rows = stmt.executeUpdate();
            if (rows == 0) {
                throw new SQLException("Failed to update request status.");
            }
        }

        // 3. Automatic Skill Coverage: Mark skills as covered and save team member into MySQL
        if (newStatus.equalsIgnoreCase("Accepted")) {
            ProjectService.addTeamMember(targetProjectId, applicantStudentId, "Member");
        }
    }

    public static int getRequestCountForProject(int projectId) throws Exception {
        String sql = "SELECT COUNT(*) FROM team_requests WHERE project_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, projectId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    private static TeamRequest mapResultSetToTeamRequest(ResultSet rs) throws SQLException {
        TeamRequest req = new TeamRequest(
            rs.getInt("request_id"),
            rs.getInt("project_id"),
            rs.getInt("student_id"),
            rs.getString("message"),
            rs.getString("status")
        );
        req.setCreatedAt(rs.getTimestamp("created_at"));
        req.setUpdatedAt(rs.getTimestamp("updated_at"));
        req.setProjectTitle(rs.getString("project_title"));
        req.setStudentName(rs.getString("student_name"));
        req.setStudentSkills(rs.getString("student_skills"));
        try { req.setStudentDepartment(rs.getString("student_department")); } catch (SQLException ignored) {}
        try { req.setStudentYear(rs.getString("student_year")); } catch (SQLException ignored) {}
        req.setProjectRequiredSkills(rs.getString("project_skills"));

        MatchResult match = SkillMatcher.calculateMatch(req.getStudentSkills(), req.getProjectRequiredSkills());
        req.setMatchPercentage(match.getPercentage());

        return req;
    }
}
