package com.learnsphere.content.repository;

import com.learnsphere.content.entity.ContentSyncQueue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentSyncQueueRepository extends JpaRepository<ContentSyncQueue, ContentSyncQueue.SyncKey> {
}
