package com.skilltrack.repository;

import com.skilltrack.entity.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {

    List<Recommendation> findByStudent_Id(Long studentId);

    List<Recommendation> findByStudent_IdAndCompletedFalse(Long studentId);

    List<Recommendation> findByStudent_IdOrderByPriorityAscCreatedAtDesc(Long studentId);

    @Modifying
    @Transactional
    void deleteByStudent_Id(Long studentId);
}
