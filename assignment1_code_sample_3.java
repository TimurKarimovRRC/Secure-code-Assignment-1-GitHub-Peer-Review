import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Properties;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SafeApp {

    private static final Logger logger = Logger.getLogger(SafeApp.class.getName());

    // Read config from environment variables (no hard-coded secrets)
    private static final String DB_URL = getRequiredEnv("DB_URL");
    private static final String DB_USER = getRequiredEnv("DB_USER");
    private static final String DB_PASSWORD = getRequiredEnv("DB_PASSWORD");

    // Use HTTPS
    private static final String DATA_URL = "https://insecure-api.com/get-data";

    private static String getRequiredEnv(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required environment variable: " + key);
        }
        return value;
    }

    public static String getUserInput() {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Enter your name: ");
            return scanner.nextLine();
        }
    }

    // Safer: do NOT execute shell commands. Just simulate or use a real email service/library.
    public static void sendEmail(String to, String subject, String body) {
        try {
            // Placeholder: integrate with a proper SMTP library (JavaMail) or trusted email API.
            logger.info("Email queued to=" + to + " subject=" + subject);
        } catch (Exception exception) {
            logger.log(Level.WARNING, "Email send failed.", exception);
            System.out.println("Error sending email.");
        }
    }

    public static String getData() {
        StringBuilder result = new StringBuilder();

        HttpURLConnection connection = null;
        try {
            URL url = new URL(DATA_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);

            int statusCode = connection.getResponseCode();
            InputStream inputStream = (statusCode >= 200 && statusCode < 300)
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
            }

            if (statusCode < 200 || statusCode >= 300) {
                logger.warning("Non-success HTTP status: " + statusCode);
            }

        } catch (Exception exception) {
            logger.log(Level.WARNING, "Fetching data failed.", exception);
            System.out.println("Error fetching data.");
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }

        return result.toString();
    }

    public static void saveToDb(String data) {
        // Parameterized SQL to prevent SQL injection
        String query = "INSERT INTO mytable (column1, column2) VALUES (?, ?)";

        Properties properties = new Properties();
        properties.setProperty("user", DB_USER);
        properties.setProperty("password", DB_PASSWORD);

        try (Connection connection = DriverManager.getConnection(DB_URL, properties);
             PreparedStatement preparedStatement = connection.prepareStatement(query)) {

            preparedStatement.setString(1, data);
            preparedStatement.setString(2, "Another Value");

            preparedStatement.executeUpdate();
            System.out.println("Data saved to database.");

        } catch (SQLException exception) {
            logger.log(Level.WARNING, "Database operation failed.", exception);
            System.out.println("Database error.");
        }
    }

    public static void main(String[] args) {
        String userInput = getUserInput();
        String data = getData();

        saveToDb(data);
        sendEmail("admin@example.com", "User Input", userInput);
    }
}
