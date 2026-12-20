package models;

public class Student {
    private int studentId;
    private String name;
    private String email;
    private String passwordHash;
    private String department;
    private String year;
    private String skills;
    private String introduction;

    public Student() {}

    public Student(int studentId, String name, String email, String department, String year, String skills, String introduction) {
        this.studentId = studentId;
        this.name = name;
        this.email = email;
        this.passwordHash = null;
        this.department = department;
        this.year = year;
        this.skills = skills;
        this.introduction = introduction;
    }

    public Student(int studentId, String name, String email, String passwordHash, String department, String year, String skills, String introduction) {
        this.studentId = studentId;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.department = department;
        this.year = year;
        this.skills = skills;
        this.introduction = introduction;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getYear() {
        return year;
    }

    public void setYear(String year) {
        this.year = year;
    }

    public String getSkills() {
        return skills != null ? skills : "";
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public String getIntroduction() {
        return introduction != null ? introduction : "";
    }

    public void setIntroduction(String introduction) {
        this.introduction = introduction;
    }
}
