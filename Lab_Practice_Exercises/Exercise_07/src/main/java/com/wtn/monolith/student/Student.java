package com.wtn.monolith.student;

import jakarta.persistence.*;

@Entity
@Table(name = "students")
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String departmentCode;
    private String email;

    public Student() {}
    public Student(String name, String departmentCode, String email) {
        this.name = name;
        this.departmentCode = departmentCode;
        this.email = email;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDepartmentCode() { return departmentCode; }
    public void setDepartmentCode(String departmentCode) { this.departmentCode = departmentCode; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
