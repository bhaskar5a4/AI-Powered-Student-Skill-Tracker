package com.skilltrack.repository;

import com.skilltrack.entity.StudentBadge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentBadgeRepository extends JpaRepository<StudentBadge, Long> {

    List<StudentBadge> findByStudent_Id(Long studentId);

    boolean existsByStudent_IdAndBadge_Id(Long studentId, Long badgeId);

    long countByStudent_Id(Long studentId);
}
