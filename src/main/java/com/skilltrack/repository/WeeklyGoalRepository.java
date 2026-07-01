package com.skilltrack.repository;

import com.skilltrack.entity.WeeklyGoal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WeeklyGoalRepository extends JpaRepository<WeeklyGoal, Long> {

    Optional<WeeklyGoal> findTopByActiveTrueOrderByCreatedAtDesc();

    List<WeeklyGoal> findAllByOrderByCreatedAtDesc();
}
