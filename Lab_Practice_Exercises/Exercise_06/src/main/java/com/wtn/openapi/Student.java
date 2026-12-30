package com.wtn.openapi;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Student record schema")
public class Student {

    @Schema(description = "Unique student identifier", example = "101")
    private Long studentId;

    @Schema(description = "Full name of the student", example = "Ananya")
    private String studentName;

    @Schema(description = "Academic department code", example = "CSE")
    private String department;

    @Schema(description = "Student email address", example = "ananya@example.com")
    private String email;

    @Schema(description = "Marks obtained (0-100)", example = "91")
    private Integer marks;

    public Student() {
    }

    public Student(Long studentId, String studentName, String department, String email, Integer marks) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.department = department;
        this.email = email;
        this.marks = marks;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Integer getMarks() {
        return marks;
    }

    public void setMarks(Integer marks) {
        this.marks = marks;
    }
}
