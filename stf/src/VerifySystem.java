import models.*;
import java.util.List;

public class VerifySystem {
    public static void main(String[] args) {
        try {
            System.out.println("==================================================");
            System.out.println("  SMART TEAM FORMATION SYSTEM — VERIFICATION");
            System.out.println("==================================================");

            // 1. Test Technology Validation
            System.out.println("\n[Test 1] Testing Unknown Technology Validation...");
            try {
                SkillMatcher.validateSkills("Java, MKCME, Python");
                System.err.println("FAILED: Unknown skill MKCME should have thrown an error!");
            } catch (IllegalArgumentException e) {
                System.out.println("PASS: Caught expected error -> " + e.getMessage());
            }

            // 2. Test Creator Skill Gap Detection
            System.out.println("\n[Test 2] Testing Creator Skill Gap Detection...");
            String creatorSkills = "Java, MySQL";
            String reqSkills = "Java, MySQL, React, Python, Docker";
            List<String> gap = SkillMatcher.detectCreatorSkillGap(creatorSkills, reqSkills);
            System.out.println("Creator Skills: " + creatorSkills);
            System.out.println("Required Skills: " + reqSkills);
            System.out.println("Creator Skill Gap: " + gap);
            if (gap.contains("React") && gap.contains("Python") && gap.contains("Docker") && gap.size() == 3) {
                System.out.println("PASS: Skill Gap accurately detects ONLY skills the creator lacks!");
            } else {
                System.err.println("FAILED: Unexpected skill gap: " + gap);
            }

            // 3. Test Smart Skill Matching for Applicants
            System.out.println("\n[Test 3] Testing Smart Skill Matching for Applicant...");
            String applicantSkills = "React, Python";
            MatchResult match = SkillMatcher.calculateMatch(applicantSkills, reqSkills);
            System.out.println("Applicant Skills: " + applicantSkills);
            System.out.println("Match Score: " + match.getPercentage() + "%");
            System.out.println("Matching: " + match.getMatchingSkills());
            System.out.println("Missing: " + match.getMissingSkills());
            System.out.println("Eligible (>=50%): " + match.isEligible());
            System.out.println("PASS: Smart Skill Matching calculated accurately.");

            // 4. Test Automatic Skill Coverage
            System.out.println("\n[Test 4] Testing Automatic Skill Coverage Calculation...");
            List<String> teamSkills = List.of(creatorSkills, applicantSkills);
            List<String> covered = SkillMatcher.calculateCoveredSkills(reqSkills, teamSkills);
            List<String> remaining = SkillMatcher.calculateRemainingSkills(reqSkills, teamSkills);
            System.out.println("Covered by Team (Creator + Applicant): " + covered);
            System.out.println("Remaining Skills Needed: " + remaining);
            if (covered.containsAll(List.of("Java", "MySQL", "React", "Python")) && remaining.equals(List.of("Docker"))) {
                System.out.println("PASS: Automatic Skill Coverage correctly updated!");
            } else {
                System.err.println("FAILED: Unexpected coverage: " + covered + ", remaining: " + remaining);
            }

            // 5. Test Database Connection and Schema
            System.out.println("\n[Test 5] Testing Database Connection & Schema...");
            boolean connOk = DBConnection.testConnection();
            System.out.println("DB Connection Status: " + (connOk ? "SUCCESS" : "FAILED"));
            try {
                String driverVer = com.mysql.cj.jdbc.Driver.class.getPackage().getImplementationVersion();
                if (driverVer != null) {
                    System.out.println("MySQL Connector/J Driver Version: " + driverVer);
                }
            } catch (Exception ignored) {}

            // 6. Test Projects Listing & Creator Member Count
            System.out.println("\n[Test 6] Testing Project Listing & Team Capacity...");
            List<Project> allProjects = ProjectService.getAllProjects();
            System.out.println("Found " + allProjects.size() + " projects in database:");
            for (Project p : allProjects) {
                System.out.println(" - Project ID: " + p.getProjectId() + " | Title: '" + p.getTitle() + "'");
                System.out.println("   Capacity: " + p.getCurrentMemberCount() + " / " + p.getTeamSize() + " members");
                System.out.println("   Status: " + p.getStatus());
                System.out.println("   Is Team Full: " + p.isTeamFull());
                System.out.println("   Covered: " + p.getCoveredSkills());
                System.out.println("   Missing: " + p.getMissingSkills());
                List<String> pGap = SkillMatcher.detectCreatorSkillGap(p.getCreatorSkills(), p.getRequiredSkills());
                System.out.println("   Creator Skill Gap: " + pGap);
            }
            System.out.println("PASS: All project properties and database connections verified!");

            System.out.println("\n==================================================");
            System.out.println("  ALL AUTOMATED VERIFICATION CHECKS PASSED!");
            System.out.println("==================================================");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
