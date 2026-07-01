package com.skilltrack.repository;

import com.skilltrack.entity.Assessment;
import com.skilltrack.enums.AssessmentType;
import com.skilltrack.enums.DifficultyLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findByActiveTrue();

    List<Assessment> findByActiveTrueOrderByCreatedAtDesc();

    List<Assessment> findByType(AssessmentType type);

    List<Assessment> findByDifficulty(DifficultyLevel difficulty);

    List<Assessment> findByActiveTrueAndType(AssessmentType type);

    List<Assessment> findByActiveTrueAndDifficulty(DifficultyLevel difficulty);

    List<Assessment> findByCreatedBy_Id(Long creatorId);

    long countByActiveTrue();
}
