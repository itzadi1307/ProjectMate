package models;

import java.sql.Timestamp;

public class TeamRequest {
    private int requestId;
    private int projectId;
    private int studentId;
    private String message;
    private String status; // Pending, Accepted, Rejected
    private Timestamp createdAt;
    private Timestamp updatedAt;

    // Display fields for UI binding
    private String projectTitle;
    private String projectCreatorName;
    private String studentName;
    private String studentSkills;
    private String studentDepartment;
    private String studentYear;
    private String projectRequiredSkills;
    private double matchPercentage;

    public String getStudentDepartment() {
        return studentDepartment != null ? studentDepartment : "";
    }

    public void setStudentDepartment(String studentDepartment) {
        this.studentDepartment = studentDepartment;
    }

    public String getStudentYear() {
        return studentYear != null ? studentYear : "";
    }

    public void setStudentYear(String studentYear) {
        this.studentYear = studentYear;
    }

    public TeamRequest() {}

    public TeamRequest(int requestId, int projectId, int studentId, String message, String status) {
        this.requestId = requestId;
        this.projectId = projectId;
        this.studentId = studentId;
        this.message = message;
        this.status = status;
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public int getProjectId() {
        return projectId;
    }

    public void setProjectId(int projectId) {
        this.projectId = projectId;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getMessage() {
        return message != null ? message : "";
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getStatus() {
        return status != null ? status : "Pending";
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getProjectTitle() {
        return projectTitle != null ? projectTitle : "Unknown Project";
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getProjectCreatorName() {
        return projectCreatorName != null ? projectCreatorName : "Unknown";
    }

    public void setProjectCreatorName(String projectCreatorName) {
        this.projectCreatorName = projectCreatorName;
    }

    public String getStudentName() {
        return studentName != null ? studentName : "Unknown Student";
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentSkills() {
        return studentSkills != null ? studentSkills : "";
    }

    public void setStudentSkills(String studentSkills) {
        this.studentSkills = studentSkills;
    }

    public String getProjectRequiredSkills() {
        return projectRequiredSkills != null ? projectRequiredSkills : "";
    }

    public void setProjectRequiredSkills(String projectRequiredSkills) {
        this.projectRequiredSkills = projectRequiredSkills;
    }

    public double getMatchPercentage() {
        return matchPercentage;
    }

    public void setMatchPercentage(double matchPercentage) {
        this.matchPercentage = matchPercentage;
    }
}
