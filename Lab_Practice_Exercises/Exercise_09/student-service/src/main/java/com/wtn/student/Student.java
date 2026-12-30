package com.wtn.student;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.*;
@Entity @Table(name="students")
public class Student {
 @Id private Long studentId;
 @NotBlank private String studentName;
 @NotBlank private String department;
 @NotBlank @Email @Column(unique=true,nullable=false) private String email;
 @NotNull @Min(0) @Max(100) private Integer marks;
 public Student(){} public Student(Long i,String n,String d,String e,Integer m){studentId=i;studentName=n;department=d;email=e;marks=m;}
 public Long getStudentId(){return studentId;} public void setStudentId(Long v){studentId=v;}
 public String getStudentName(){return studentName;} public void setStudentName(String v){studentName=v;}
 public String getDepartment(){return department;} public void setDepartment(String v){department=v;}
 public String getEmail(){return email;} public void setEmail(String v){email=v;}
 public Integer getMarks(){return marks;} public void setMarks(Integer v){marks=v;}
}