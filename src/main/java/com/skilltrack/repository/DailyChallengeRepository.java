package com.skilltrack.repository;

import com.skilltrack.entity.DailyChallenge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DailyChallengeRepository extends JpaRepository<DailyChallenge, Long> {

    @Query("SELECT dc FROM DailyChallenge dc WHERE dc.challengeDate = :date ORDER BY dc.createdAt DESC")
    List<DailyChallenge> findByDate(@Param("date") LocalDate date);

    List<DailyChallenge> findAllByOrderByChallengeDateDescCreatedAtDesc();
}
