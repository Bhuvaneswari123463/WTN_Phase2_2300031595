package com.learnsphere.user.repository;

import com.learnsphere.user.entity.UserProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserProfileRepository extends JpaRepository<UserProfile, String> {

    @Query("""
            SELECT u FROM UserProfile u
            LEFT JOIN InstructorProfile i ON i.userId = u.userId
            WHERE (:role IS NULL OR u.role = :role)
              AND (:status IS NULL OR u.accountStatus = :status)
              AND (:approvalStatus IS NULL OR i.approvalStatus = :approvalStatus)
              AND (:search IS NULL
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<UserProfile> searchUsers(
            @Param("role") String role,
            @Param("status") String status,
            @Param("approvalStatus") com.learnsphere.user.entity.ApprovalStatus approvalStatus,
            @Param("search") String search,
            Pageable pageable
    );
}
