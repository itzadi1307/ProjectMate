import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Scanner;

public class ResetPassword {

    public static boolean reset(String email, String newPassword) throws Exception {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email cannot be empty.");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }

        String cleanEmail = email.trim().toLowerCase();

        // Verify account exists
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement("SELECT student_id, name FROM students WHERE LOWER(email) = ?")) {
            checkStmt.setString(1, cleanEmail);
            try (ResultSet rs = checkStmt.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
            }
        }

        // Update password hash
        String newHash = PasswordUtil.hashPassword(newPassword);
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement upStmt = conn.prepareStatement("UPDATE students SET password_hash = ? WHERE LOWER(email) = ?")) {
            upStmt.setString(1, newHash);
            upStmt.setString(2, cleanEmail);
            return upStmt.executeUpdate() > 0;
        }
    }

    public static void main(String[] args) {
        String email = "";
        String newPassword = "";

        if (args.length >= 2) {
            email = args[0].trim();
            newPassword = args[1].trim();
        } else {
            Scanner sc = new Scanner(System.in);
            System.out.print("Enter your registered email address: ");
            email = sc.nextLine().trim();
            System.out.print("Enter new password (at least 6 characters): ");
            newPassword = sc.nextLine().trim();
        }

        try {
            boolean success = reset(email, newPassword);
            if (success) {
                System.out.println("\nSUCCESS: Password for " + email + " has been successfully reset!");
                System.out.println("You can now log in using your new password.");
            } else {
                System.out.println("\nERROR: No account found with email: " + email);
            }
        } catch (Exception e) {
            System.err.println("\nERROR: " + e.getMessage());
        }
    }
}
