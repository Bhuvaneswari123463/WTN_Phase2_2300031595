package com.wtn.marks;

import jakarta.persistence.*; import jakarta.validation.constraints.*;
@Entity @Table(name="marks") public class Mark {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @NotNull private Long studentId; @NotNull private Long courseId; @NotNull @Min(0) @Max(100) private Integer score;
 public Long getId(){return id;} public void setId(Long v){id=v;} public Long getStudentId(){return studentId;} public void setStudentId(Long v){studentId=v;} public Long getCourseId(){return courseId;} public void setCourseId(Long v){courseId=v;} public Integer getScore(){return score;} public void setScore(Integer v){score=v;}
}