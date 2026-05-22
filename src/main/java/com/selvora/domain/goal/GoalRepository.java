package com.selvora.domain.goal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface GoalRepository extends JpaRepository<Goal, Long> {
    List<Goal> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    Optional<Goal> findByIdAndOwnerId(Long id, Long ownerId);
    List<Goal> findByOwnerIdAndStatus(Long ownerId, Goal.GoalStatus status);

    @Query("SELECT DISTINCT g.category FROM Goal g WHERE g.ownerId = :ownerId")
    List<String> findDistinctCategoriesByOwnerId(Long ownerId);
}
