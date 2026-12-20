package models;

public class Project {
    private int projectId;
    private String title;
    private String description;
    private String requiredSkills;
    private int teamSize;
    private String domain;
    private int createdBy;
    private String creatorName;
    private String creatorSkills;
    private String status = "Recruiting";
    private int currentMemberCount = 1; // Creator counts as 1 member
    private String coveredSkills = "";
    private String missingSkills = "";
    private java.sql.Timestamp createdAt;

    public java.sql.Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(java.sql.Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Project() {}

    public Project(int projectId, String title, String description, String requiredSkills, int teamSize, String domain, int createdBy) {
        this.projectId = projectId;
        this.title = title;
        this.description = description;
        this.requiredSkills = requiredSkills;
        this.teamSize = teamSize;
        this.domain = domain;
        this.createdBy = createdBy;
    }

    public int getProjectId() {
        return projectId;
    }

    public void setProjectId(int projectId) {
        this.projectId = projectId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRequiredSkills() {
        return requiredSkills != null ? requiredSkills : "";
    }

    public void setRequiredSkills(String requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public int getTeamSize() {
        return teamSize;
    }

    public void setTeamSize(int teamSize) {
        this.teamSize = teamSize;
    }

    public String getDomain() {
        return domain != null ? domain : "General";
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public int getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(int createdBy) {
        this.createdBy = createdBy;
    }

    public String getCreatorName() {
        return creatorName != null ? creatorName : "Unknown";
    }

    public void setCreatorName(String creatorName) {
        this.creatorName = creatorName;
    }

    public String getCreatorSkills() {
        return creatorSkills != null ? creatorSkills : "";
    }

    public void setCreatorSkills(String creatorSkills) {
        this.creatorSkills = creatorSkills;
    }

    public String getStatus() {
        return status != null ? status : "Recruiting";
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getCurrentMemberCount() {
        return currentMemberCount;
    }

    public void setCurrentMemberCount(int currentMemberCount) {
        this.currentMemberCount = currentMemberCount;
    }

    public boolean isTeamFull() {
        return currentMemberCount >= teamSize || "Team Formed".equalsIgnoreCase(status);
    }

    public String getCoveredSkills() {
        return coveredSkills != null ? coveredSkills : "";
    }

    public void setCoveredSkills(String coveredSkills) {
        this.coveredSkills = coveredSkills;
    }

    public String getMissingSkills() {
        return missingSkills != null ? missingSkills : "";
    }

    public void setMissingSkills(String missingSkills) {
        this.missingSkills = missingSkills;
    }
}
