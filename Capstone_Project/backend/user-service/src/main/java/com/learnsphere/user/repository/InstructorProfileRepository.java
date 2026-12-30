package com.learnsphere.user.repository;

import com.learnsphere.user.entity.InstructorProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstructorProfileRepository extends JpaRepository<InstructorProfile, String> {
}
