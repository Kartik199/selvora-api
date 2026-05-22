package com.selvora.domain.recurring;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecurringEventRepository extends JpaRepository<RecurringEvent, Long> {
    List<RecurringEvent> findByOwnerIdOrderByNextDueDateAsc(Long ownerId);
    Optional<RecurringEvent> findByIdAndOwnerId(Long id, Long ownerId);
    List<RecurringEvent> findByStatusAndNextDueDateLessThanEqual(RecurringEvent.EventStatus status, LocalDate date);
}
