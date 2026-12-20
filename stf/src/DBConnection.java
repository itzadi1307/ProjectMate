import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    private static String dbUrl = "jdbc:mysql://localhost:3306/smart_team?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static String dbUser = "root";
    private static String dbPassword = "root";
    private static boolean passwordResolved = false;

    static {
        try {
            // Explicitly load MySQL Connector/J driver class
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL Driver not found in classpath: " + e.getMessage());
        }
    }

    public static void setCredentials(String user, String password) {
        dbUser = user;
        dbPassword = password;
        passwordResolved = true;
    }

    public static Connection getConnection() throws SQLException {
        if (passwordResolved) {
            return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
        }

        // Try configured password first (e.g. "root")
        try {
            Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
            passwordResolved = true;
            return conn;
        } catch (SQLException e) {
            // If access denied for user root, automatically try fallback password
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("access denied for user 'root'")) {
                try {
                    String altPass = "root".equals(dbPassword) ? "" : "root";
                    Connection conn = DriverManager.getConnection(dbUrl, dbUser, altPass);
                    dbPassword = altPass;
                    passwordResolved = true;
                    return conn;
                } catch (SQLException ex) {
                    throw new SQLException("Unable to connect to MySQL database 'smart_team' with user 'root'. Please check MySQL root credentials.", ex);
                }
            }
            throw e;
        }
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
