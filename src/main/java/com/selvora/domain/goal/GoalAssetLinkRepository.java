package com.selvora.domain.goal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GoalAssetLinkRepository extends JpaRepository<GoalAssetLink, Long> {
    List<GoalAssetLink> findByGoalId(Long goalId);
    boolean existsByGoalIdAndLinkedTypeAndLinkedId(Long goalId, GoalAssetLink.LinkedType linkedType, Long linkedId);
}
