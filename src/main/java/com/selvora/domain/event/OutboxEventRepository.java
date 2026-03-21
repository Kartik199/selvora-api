package com.selvora.domain.event;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for OutboxEvent entities.
 * Used by OutboxPoller to find unpublished events.
 */
@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    List<OutboxEvent> findByPublishedFalseOrderByCreatedAtAsc();

    /**
     * Monitoring
     */
    int countByPublishedFalse();
}