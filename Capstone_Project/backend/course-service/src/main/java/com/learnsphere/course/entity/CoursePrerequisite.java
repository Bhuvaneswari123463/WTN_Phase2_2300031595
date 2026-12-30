package com.learnsphere.course.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "course_prerequisites")
public class CoursePrerequisite {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, columnDefinition = "CHAR(36)")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "prerequisite_text", length = 300, nullable = false)
    private String prerequisiteText;

    @Column(name = "position", nullable = false)
    private int position;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }
    public String getPrerequisiteText() { return prerequisiteText; }
    public void setPrerequisiteText(String prerequisiteText) { this.prerequisiteText = prerequisiteText; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}
