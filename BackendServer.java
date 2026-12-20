import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import models.Project;
import models.Student;
import models.TeamRequest;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Smart Project Team Formation System - Full-Stack Java REST Backend
 * 
 * Provides:
 * 1. Embedded HTTP Web Server for static frontend assets (HTML, CSS, JS)
 * 2. REST API endpoints connecting directly to MySQL database:
 *    - /api/auth/login
 *    - /api/auth/register
 *    - /api/auth/profile
 *    - /api/auth/reset-password
 *    - /api/projects
 *    - /api/projects/members
 *    - /api/requests
 *    - /api/stats
 * 
 * Compiles and runs with pure Java SE (No heavyweight frameworks required).
 */
public class BackendServer {
    private static final int PORT = 8080;

    public static void main(String[] args) {
        try {
            // Test MySQL Connection
            boolean dbOk = DBConnection.testConnection();
            System.out.println("==================================================================");
            System.out.println("  Smart Project Team Formation System - Java + MySQL Backend");
            System.out.println("==================================================================");
            if (dbOk) {
                System.out.println("[DB] Connected to MySQL database 'smart_team' successfully.");
                try (Connection conn = DBConnection.getConnection()) {
                    ProjectService.ensureDatabaseSchema(conn);
                } catch (Exception e) {
                    System.out.println("[DB] Schema check notice: " + e.getMessage());
                }
            } else {
                System.out.println("[WARNING] MySQL database not reachable on localhost:3306.");
                System.out.println("          Please check if MySQL server is running.");
            }

            int port = 8080;
            HttpServer server = null;
            for (int p = 8080; p <= 8089; p++) {
                try {
                    server = HttpServer.create(new InetSocketAddress(p), 0);
                    port = p;
                    break;
                } catch (java.net.BindException e) {
                    // Port already in use, try next
                }
            }

            if (server == null) {
                System.err.println("Failed to bind server: All ports 8080-8089 are currently in use.");
                return;
            }

            // API Routes
            server.createContext("/api/auth/login", new LoginHandler());
            server.createContext("/api/auth/register", new RegisterHandler());
            server.createContext("/api/auth/profile", new ProfileHandler());
            server.createContext("/api/auth/reset-password", new ResetPasswordHandler());
            server.createContext("/api/projects/members", new ProjectMembersHandler());
            server.createContext("/api/projects", new ProjectsHandler());
            server.createContext("/api/requests", new RequestsHandler());
            server.createContext("/api/stats", new StatsHandler());

            // Static Web Content Route
            server.createContext("/", new StaticFileHandler());

            server.setExecutor(null); // default executor
            server.start();

            System.out.println(">> Application Link: http://localhost:" + port);
            System.out.println(">> Press Ctrl+C in CMD to stop server.");
            System.out.println("==================================================================");
        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
        }
    }

    // ==========================================
    // HTTP HELPERS & UTILITIES
    // ==========================================

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[2048];
        int read;
        while ((read = is.read(buffer)) != -1) {
            baos.write(buffer, 0, read);
        }
        return new String(baos.toByteArray(), StandardCharsets.UTF_8);
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String jsonResponse) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");

        byte[] bytes = jsonResponse.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void handleCorsPreflight(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        exchange.sendResponseHeaders(204, -1);
    }

    private static Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null) return map;
        String s = json.trim();
        if (s.startsWith("{")) s = s.substring(1);
        if (s.endsWith("}")) s = s.substring(0, s.length() - 1);

        int i = 0;
        int n = s.length();
        while (i < n) {
            // skip whitespace and commas
            while (i < n && (Character.isWhitespace(s.charAt(i)) || s.charAt(i) == ',')) i++;
            if (i >= n) break;

            // read key
            String key = null;
            if (s.charAt(i) == '"') {
                i++;
                StringBuilder sb = new StringBuilder();
                while (i < n && s.charAt(i) != '"') {
                    if (s.charAt(i) == '\\' && i + 1 < n) i++;
                    sb.append(s.charAt(i++));
                }
                if (i < n && s.charAt(i) == '"') i++;
                key = sb.toString();
            } else {
                int start = i;
                while (i < n && s.charAt(i) != ':' && !Character.isWhitespace(s.charAt(i))) i++;
                key = s.substring(start, i);
            }

            // find colon
            while (i < n && s.charAt(i) != ':') i++;
            if (i < n && s.charAt(i) == ':') i++;
            while (i < n && Character.isWhitespace(s.charAt(i))) i++;
            if (i >= n) break;

            // read value
            String val = null;
            if (s.charAt(i) == '"') {
                i++;
                StringBuilder sb = new StringBuilder();
                while (i < n) {
                    char c = s.charAt(i);
                    if (c == '\\' && i + 1 < n) {
                        char next = s.charAt(i + 1);
                        if (next == '"') { sb.append('"'); i += 2; continue; }
                        else if (next == '\\') { sb.append('\\'); i += 2; continue; }
                        else if (next == 'n') { sb.append('\n'); i += 2; continue; }
                        else if (next == 'r') { sb.append('\r'); i += 2; continue; }
                        else if (next == 't') { sb.append('\t'); i += 2; continue; }
                        else { sb.append(next); i += 2; continue; }
                    }
                    if (c == '"') {
                        i++;
                        break;
                    }
                    sb.append(c);
                    i++;
                }
                val = sb.toString();
            } else {
                int start = i;
                while (i < n && s.charAt(i) != ',' && s.charAt(i) != '}') i++;
                val = s.substring(start, i).trim();
            }

            if (key != null) {
                map.put(key, val != null ? val : "");
            }
        }
        return map;
    }

    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            String[] kv = pair.split("=");
            if (kv.length == 2) {
                map.put(kv[0], kv[1]);
            }
        }
        return map;
    }

    public static String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < ' ') {
                        String t = "000" + Integer.toHexString(ch);
                        sb.append("\\u").append(t.substring(t.length() - 4));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.toString();
    }

    private static String studentToJson(Student s) {
        return "{" +
            "\"id\":" + s.getStudentId() + "," +
            "\"name\":\"" + escapeJson(s.getName()) + "\"," +
            "\"email\":\"" + escapeJson(s.getEmail()) + "\"," +
            "\"department\":\"" + escapeJson(s.getDepartment()) + "\"," +
            "\"year\":\"" + escapeJson(s.getYear()) + "\"," +
            "\"skills\":\"" + escapeJson(s.getSkills()) + "\"," +
            "\"intro\":\"" + escapeJson(s.getIntroduction()) + "\"" +
            "}";
    }

    // ==========================================
    // REST API HANDLERS
    // ==========================================

    // 1. LOGIN HANDLER
    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleCorsPreflight(exchange);
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed\"}");
                return;
            }

            try {
                String body = readRequestBody(exchange);
                Map<String, String> data = parseSimpleJson(body);
                String emailOrId = data.get("email");
                String password = data.get("password");

                Student student = AuthService.login(emailOrId, password);
                if (student != null) {
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"user\":" + studentToJson(student) + "}");
                } else {
                    sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Invalid credentials\"}");
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // 2. REGISTER HANDLER
    static class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleCorsPreflight(exchange);
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed\"}");
                return;
            }

            try {
                String body = readRequestBody(exchange);
                Map<String, String> data = parseSimpleJson(body);

                Student student = AuthService.register(
                    data.get("name"),
                    data.get("email"),
                    data.get("password"),
                    data.get("department"),
                    data.get("year"),
                    data.get("skills"),
                    data.get("intro") != null ? data.get("intro") : "Motivated student eager to collaborate."
                );

                sendJsonResponse(exchange, 201, "{\"success\":true,\"user\":" + studentToJson(student) + "}");
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // 3. PROFILE HANDLER
    static class ProfileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleCorsPreflight(exchange);
                return;
            }

            String method = exchange.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
                String studentIdStr = params.get("id");
                if (studentIdStr == null) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Missing student id\"}");
                    return;
                }
                try {
                    Student student = StudentService.getStudentById(Integer.parseInt(studentIdStr));
                    if (student != null) {
                        sendJsonResponse(exchange, 200, "{\"success\":true,\"user\":" + studentToJson(student) + "}");
                    } else {
                        sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Student not found\"}");
                    }
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            } else if ("PUT".equalsIgnoreCase(method)) {
                try {
                    String body = readRequestBody(exchange);
                    Map<String, String> data = parseSimpleJson(body);
                    int studentId = Integer.parseInt(data.get("id"));

                    Student updated = StudentService.updateProfile(
                        studentId,
                        data.get("name"),
                        data.get("email"),
                        data.get("department"),
                        data.get("year"),
                        data.get("skills"),
                        data.get("intro")
                    );

                    sendJsonResponse(exchange, 200, "{\"success\":true,\"user\":" + studentToJson(updated) + "}");
                } catch (Exception e) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            }
        }
    }

    // 4. RESET PASSWORD HANDLER
    static class ResetPasswordHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleCorsPreflight(exchange);
                return;
            }
            try {
                String body = readRequestBody(exchange);
                Map<String, String> data = parseSimpleJson(body);
                String email = data.get("email");
                String newPass = data.get("newPassword");

                boolean ok = ResetPassword.reset(email, newPass);
                if (ok) {
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Password reset successfully\"}");
                } else {
                    sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Student email not found\"}");
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // 5. PROJECTS HANDLER (GET ALL & POST CREATE)
    static class ProjectsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleCorsPreflight(exchange);
                return;
            }

            String method = exchange.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                try {
                    List<Project> list = ProjectService.getAllProjects();
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < list.size(); i++) {
                        Project p = list.get(i);
                        List<Student> teamMembers = ProjectService.getProjectTeamMembers(p.getProjectId());
                        
                        sb.append("{")
                          .append("\"id\":").append(p.getProjectId()).append(",")
                          .append("\"title\":\"").append(escapeJson(p.getTitle())).append("\",")
                          .append("\"domain\":\"").append(escapeJson(p.getDomain())).append("\",")
                          .append("\"description\":\"").append(escapeJson(p.getDescription())).append("\",")
                          .append("\"requiredSkills\":\"").append(escapeJson(p.getRequiredSkills())).append("\",")
                          .append("\"creatorId\":").append(p.getCreatedBy()).append(",")
                          .append("\"creatorName\":\"").append(escapeJson(p.getCreatorName())).append("\",")
                          .append("\"creatorSkills\":\"").append(escapeJson(p.getCreatorSkills())).append("\",")
                          .append("\"teamSize\":").append(p.getTeamSize()).append(",")
                          .append("\"status\":\"").append(escapeJson(p.getStatus() != null ? p.getStatus() : "Recruiting")).append("\",")
                          .append("\"coveredSkills\":\"").append(escapeJson(p.getCoveredSkills())).append("\",")
                          .append("\"missingSkills\":\"").append(escapeJson(p.getMissingSkills())).append("\",")
                          .append("\"createdAt\":\"").append(p.getCreatedAt() != null ? p.getCreatedAt().toString().split(" ")[0] : "").append("\",")
                          .append("\"members\":[");
                        
                        for (int m = 0; m < teamMembers.size(); m++) {
                            sb.append(teamMembers.get(m).getStudentId());
                            if (m < teamMembers.size() - 1) sb.append(",");
                        }
                        sb.append("]}");
                        if (i < list.size() - 1) sb.append(",");
                    }
                    sb.append("]");
                    sendJsonResponse(exchange, 200, sb.toString());
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                try {
                    String body = readRequestBody(exchange);
                    Map<String, String> data = parseSimpleJson(body);

                    int creatorId = Integer.parseInt(data.get("creatorId"));
                    String title = data.get("title");
                    String domain = data.get("domain");
                    String desc = data.get("description");
                    String skills = data.get("requiredSkills");
                    int teamSize = Integer.parseInt(data.get("teamSize"));

                    Project newProj = ProjectService.createProject(title, desc, skills, teamSize, domain, creatorId);
                    sendJsonResponse(exchange, 201, "{\"success\":true,\"id\":" + newProj.getProjectId() + "}");
                } catch (Exception e) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            }
        }
    }

    // 6. PROJECT MEMBERS ROSTER HANDLER
    static class ProjectMembersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleCorsPreflight(exchange);
                return;
            }
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String projIdStr = params.get("projectId");
            if (projIdStr == null) {
                sendJsonResponse(exchange, 400, "{\"error\":\"Missing projectId\"}");
                return;
            }
            try {
                List<Student> members = ProjectService.getProjectTeamMembers(Integer.parseInt(projIdStr));
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < members.size(); i++) {
                    sb.append(studentToJson(members.get(i)));
                    if (i < members.size() - 1) sb.append(",");
                }
                sb.append("]");
                sendJsonResponse(exchange, 200, sb.toString());
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // 7. REQUESTS HANDLER (GET INCOMING/OUTGOING, POST SUBMIT, PUT RESPOND)
    static class RequestsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleCorsPreflight(exchange);
                return;
            }

            String method = exchange.getRequestMethod();
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());

            if ("GET".equalsIgnoreCase(method)) {
                try {
                    String creatorIdStr = params.get("creatorId");
                    String studentIdStr = params.get("studentId");
                    List<TeamRequest> reqs = new ArrayList<>();

                    if (creatorIdStr != null) {
                        reqs = RequestService.getIncomingRequestsForCreator(Integer.parseInt(creatorIdStr));
                    } else if (studentIdStr != null) {
                        reqs = RequestService.getMySubmittedRequests(Integer.parseInt(studentIdStr));
                    }

                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < reqs.size(); i++) {
                        TeamRequest r = reqs.get(i);
                        sb.append("{")
                          .append("\"id\":").append(r.getRequestId()).append(",")
                          .append("\"projectId\":").append(r.getProjectId()).append(",")
                          .append("\"projectTitle\":\"").append(escapeJson(r.getProjectTitle())).append("\",")
                          .append("\"projectCreatorName\":\"").append(escapeJson(r.getProjectCreatorName())).append("\",")
                          .append("\"projectRequiredSkills\":\"").append(escapeJson(r.getProjectRequiredSkills())).append("\",")
                          .append("\"studentId\":").append(r.getStudentId()).append(",")
                          .append("\"studentName\":\"").append(escapeJson(r.getStudentName())).append("\",")
                          .append("\"studentSkills\":\"").append(escapeJson(r.getStudentSkills())).append("\",")
                          .append("\"studentDepartment\":\"").append(escapeJson(r.getStudentDepartment())).append("\",")
                          .append("\"studentYear\":\"").append(escapeJson(r.getStudentYear())).append("\",")
                          .append("\"status\":\"").append(escapeJson(r.getStatus())).append("\",")
                          .append("\"message\":\"").append(escapeJson(r.getMessage())).append("\",")
                          .append("\"matchScore\":").append(r.getMatchPercentage()).append(",")
                          .append("\"createdAt\":\"").append(r.getCreatedAt() != null ? r.getCreatedAt().toString().split(" ")[0] : "").append("\"")
                          .append("}");
                        if (i < reqs.size() - 1) sb.append(",");
                    }
                    sb.append("]");
                    sendJsonResponse(exchange, 200, sb.toString());
                } catch (Exception e) {
                    sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                try {
                    String body = readRequestBody(exchange);
                    Map<String, String> data = parseSimpleJson(body);

                    int projectId = Integer.parseInt(data.get("projectId"));
                    int studentId = Integer.parseInt(data.get("studentId"));
                    String message = data.get("message");

                    TeamRequest req = RequestService.submitRequest(projectId, studentId, message);
                    if (req != null) {
                        sendJsonResponse(exchange, 201, "{\"success\":true,\"message\":\"Request submitted\"}");
                    } else {
                        sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Failed to submit request\"}");
                    }
                } catch (Exception e) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            } else if ("PUT".equalsIgnoreCase(method)) {
                try {
                    String body = readRequestBody(exchange);
                    Map<String, String> data = parseSimpleJson(body);

                    int requestId = Integer.parseInt(data.get("requestId"));
                    String newStatus = data.get("status");
                    int creatorId = Integer.parseInt(data.get("creatorId"));

                    RequestService.updateRequestStatus(requestId, newStatus, creatorId);
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Status updated\"}");
                } catch (Exception e) {
                    sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            }
        }
    }

    // 8. STATS HANDLER
    static class StatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleCorsPreflight(exchange);
                return;
            }
            Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
            String studentIdStr = params.get("studentId");
            int studentId = studentIdStr != null ? Integer.parseInt(studentIdStr) : -1;

            try {
                List<Project> all = ProjectService.getAllProjects();
                int available = 0;
                int myProjects = 0;
                for (Project p : all) {
                    boolean isCreator = (p.getCreatedBy() == studentId);
                    boolean isMember = ProjectService.isStudentTeamMember(p.getProjectId(), studentId);
                    if (isCreator || isMember) {
                        myProjects++;
                    } else if ("Recruiting".equalsIgnoreCase(p.getStatus()) && !p.isTeamFull()) {
                        available++;
                    }
                }

                List<TeamRequest> incoming = RequestService.getIncomingRequestsForCreator(studentId);
                int pendingIncoming = 0;
                for (TeamRequest r : incoming) {
                    if ("Pending".equalsIgnoreCase(r.getStatus())) pendingIncoming++;
                }

                List<TeamRequest> outgoing = RequestService.getMySubmittedRequests(studentId);
                int acceptedOutgoing = 0;
                for (TeamRequest r : outgoing) {
                    if ("Accepted".equalsIgnoreCase(r.getStatus())) acceptedOutgoing++;
                }

                String json = "{" +
                    "\"availableProjects\":" + available + "," +
                    "\"myProjects\":" + myProjects + "," +
                    "\"pendingRequests\":" + pendingIncoming + "," +
                    "\"acceptedRequests\":" + acceptedOutgoing +
                    "}";

                sendJsonResponse(exchange, 200, json);
            } catch (Exception e) {
                sendJsonResponse(exchange, 500, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    // ==========================================
    // STATIC FILE HANDLER (HTML, CSS, JS)
    // ==========================================
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String uriPath = exchange.getRequestURI().getPath();
            if (uriPath.equals("/") || uriPath.isEmpty()) {
                uriPath = "/index.html";
            }

            File file = new File("." + uriPath).getCanonicalFile();
            File currentDir = new File(".").getCanonicalFile();

            if (!file.getPath().startsWith(currentDir.getPath()) || !file.exists() || file.isDirectory()) {
                String response = "404 Not Found";
                exchange.sendResponseHeaders(404, response.length());
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                return;
            }

            String contentType = "text/plain";
            String lower = file.getName().toLowerCase();
            if (lower.endsWith(".html") || lower.endsWith(".htm")) {
                contentType = "text/html; charset=UTF-8";
            } else if (lower.endsWith(".css")) {
                contentType = "text/css; charset=UTF-8";
            } else if (lower.endsWith(".js")) {
                contentType = "application/javascript; charset=UTF-8";
            } else if (lower.endsWith(".svg")) {
                contentType = "image/svg+xml";
            }

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, file.length());

            try (FileInputStream fis = new FileInputStream(file);
                 OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, read);
                }
            }
        }
    }
}
