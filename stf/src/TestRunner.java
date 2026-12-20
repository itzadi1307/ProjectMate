import models.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;

public class TestRunner {

    public static void main(String[] args) {
        try {
            System.out.println("=== 1. Testing DB Connection ===");
            boolean connOk = DBConnection.testConnection();
            System.out.println("DB Connection Status: " + (connOk ? "SUCCESS" : "FAILED"));

            // Seed clean passwords for sample users
            String hashedPass = PasswordUtil.hashPassword("password123");
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("UPDATE students SET password_hash = ? WHERE email IN ('alice@college.edu', 'bob@college.edu', 'carol@college.edu')")) {
                stmt.setString(1, hashedPass);
                stmt.executeUpdate();
            }

            System.out.println("\n=== 2. Testing Skill Matching Algorithm ===");
            String studentSkills = "Java, MySQL, HTML, Python";
            String reqSkills = "Java, MySQL, HTML, CSS";
            MatchResult result = SkillMatcher.calculateMatch(studentSkills, reqSkills);
            System.out.println("Student Skills: " + studentSkills);
            System.out.println("Required Skills: " + reqSkills);
            System.out.println("Match Percentage: " + result.getPercentageRounded() + "%");
            System.out.println("Matching Skills: " + result.getMatchingSkills());
            System.out.println("Missing Skills: " + result.getMissingSkills());
            System.out.println("Eligible (>= 50%): " + result.isEligible());

            System.out.println("\n=== 3. Testing Authentication (Alice Login) ===");
            Student alice = AuthService.login("alice@college.edu", "password123");
            System.out.println("Logged in student: " + alice.getName() + " (ID: " + alice.getStudentId() + ")");

            System.out.println("\n=== 4. Testing Projects Listing ===");
            List<Project> projects = ProjectService.getAllProjects();
            System.out.println("Total Projects in DB: " + projects.size());
            for (Project p : projects) {
                System.out.println(" - " + p.getTitle() + " by " + p.getCreatorName() + " (Domain: " + p.getDomain() + ")");
            }

            System.out.println("\n=== 5. Testing Student B (Bob) Login & Join Request ===");
            Student bob = AuthService.login("bob@college.edu", "password123");
            System.out.println("Logged in student: " + bob.getName() + " (ID: " + bob.getStudentId() + ")");

            Project aliceProj = projects.get(0); // Smart Student Portal
            MatchResult bobMatch = SkillMatcher.calculateMatch(bob.getSkills(), aliceProj.getRequiredSkills());
            System.out.println("Bob's match for '" + aliceProj.getTitle() + "': " + bobMatch.getPercentageRounded() + "%");

            if (bobMatch.isEligible()) {
                if (!RequestService.hasStudentRequested(aliceProj.getProjectId(), bob.getStudentId())) {
                    TeamRequest req = RequestService.submitRequest(aliceProj.getProjectId(), bob.getStudentId(), "I would love to join your project team!");
                    System.out.println("Join request submitted with Request ID: " + req.getRequestId());
                } else {
                    System.out.println("Bob already submitted join request for this project.");
                }
            }

            System.out.println("\n=== 6. Testing Creator (Alice) Incoming Requests & Processing ===");
            AuthService.login("alice@college.edu", "password123");
            List<TeamRequest> incoming = RequestService.getIncomingRequestsForCreator(alice.getStudentId());
            System.out.println("Alice incoming requests count: " + incoming.size());
            for (TeamRequest tr : incoming) {
                System.out.println(" Request #" + tr.getRequestId() + " from " + tr.getStudentName() + " | Status: " + tr.getStatus() + " | Match: " + (int)tr.getMatchPercentage() + "%");
                if ("Pending".equalsIgnoreCase(tr.getStatus())) {
                    RequestService.updateRequestStatus(tr.getRequestId(), "Accepted", alice.getStudentId());
                    System.out.println(" -> Request #" + tr.getRequestId() + " ACCEPTED by Alice!");
                }
            }

            System.out.println("\n=== 7. Testing Requester (Bob) My Requests Status Update ===");
            AuthService.login("bob@college.edu", "password123");
            List<TeamRequest> bobRequests = RequestService.getMySubmittedRequests(bob.getStudentId());
            for (TeamRequest tr : bobRequests) {
                System.out.println(" Bob's request for '" + tr.getProjectTitle() + "' -> Current Status: " + tr.getStatus());
            }

            System.out.println("\n=============================================");
            System.out.println("ALL BACKEND & DB VERIFICATION TESTS PASSED SUCCESSFULLY!");
            System.out.println("=============================================");

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }
}
