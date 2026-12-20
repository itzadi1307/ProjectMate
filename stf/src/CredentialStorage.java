import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

public class CredentialStorage {
    private static final String FILE_NAME = ".saved_login.properties";

    /**
     * Saves the login credentials to a persistent local properties file.
     */
    public static void save(String emailOrId, String password) {
        Properties props = new Properties();
        props.setProperty("emailOrId", emailOrId != null ? emailOrId.trim() : "");
        props.setProperty("password", password != null ? password : "");
        props.setProperty("saved", "true");
        try (FileOutputStream out = new FileOutputStream(FILE_NAME)) {
            props.store(out, "Saved SmartTeam Login Credentials");
        } catch (IOException e) {
            System.err.println("Failed to save credentials: " + e.getMessage());
        }
    }

    /**
     * Retrieves the saved email or student ID.
     */
    public static String getSavedEmailOrId() {
        Properties props = load();
        return props.getProperty("emailOrId", "");
    }

    /**
     * Retrieves the saved password.
     */
    public static String getSavedPassword() {
        Properties props = load();
        return props.getProperty("password", "");
    }

    /**
     * Checks if valid credentials exist.
     */
    public static boolean hasSavedCredentials() {
        Properties props = load();
        return "true".equals(props.getProperty("saved")) && !props.getProperty("emailOrId", "").trim().isEmpty();
    }

    /**
     * Clears saved credentials.
     */
    public static void clear() {
        File file = new File(FILE_NAME);
        if (file.exists()) {
            file.delete();
        }
    }

    private static Properties load() {
        Properties props = new Properties();
        File file = new File(FILE_NAME);
        if (file.exists()) {
            try (FileInputStream in = new FileInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                // Ignore read errors
            }
        }
        return props;
    }
}
