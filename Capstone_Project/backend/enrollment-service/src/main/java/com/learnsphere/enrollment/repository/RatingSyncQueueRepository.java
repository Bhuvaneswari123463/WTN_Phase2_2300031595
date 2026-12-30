package com.learnsphere.enrollment.repository;

import com.learnsphere.enrollment.entity.RatingSyncQueue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingSyncQueueRepository extends JpaRepository<RatingSyncQueue, String> {
}
