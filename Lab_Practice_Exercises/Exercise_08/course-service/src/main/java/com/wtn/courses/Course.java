package com.wtn.courses;

import jakarta.persistence.*; import jakarta.validation.constraints.*; import java.util.*; import com.fasterxml.jackson.annotation.JsonIgnore;
@Entity @Table(name="courses") public class Course {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @NotBlank private String name; @NotBlank private String department;
 public Long getId(){return id;} public void setId(Long v){id=v;} public String getName(){return name;} public void setName(String v){name=v;} public String getDepartment(){return department;} public void setDepartment(String v){department=v;}
}