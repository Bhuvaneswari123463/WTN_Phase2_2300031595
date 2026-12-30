package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.ReviewReply;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewReplyRepository extends JpaRepository<ReviewReply, String> {
    Optional<ReviewReply> findByReviewId(String reviewId);
}
