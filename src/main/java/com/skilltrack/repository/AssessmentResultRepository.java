package com.skilltrack.repository;

import com.skilltrack.entity.AssessmentResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssessmentResultRepository extends JpaRepository<AssessmentResult, Long> {

    List<AssessmentResult> findByStudent_IdOrderByCreatedAtDesc(Long studentId);

    List<AssessmentResult> findByAssessment_Id(Long assessmentId);

    Optional<AssessmentResult> findTopByStudent_IdAndAssessment_IdOrderByCreatedAtDesc(
            Long studentId, Long assessmentId);

    @Query("SELECT AVG(ar.percentage) FROM AssessmentResult ar WHERE ar.student.id = :studentId")
    Double findAveragePercentageByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT COUNT(ar) FROM AssessmentResult ar WHERE ar.student.id = :studentId")
    long countByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT AVG(ar.percentage) FROM AssessmentResult ar WHERE ar.assessment.id = :assessmentId")
    Double findAveragePercentageByAssessmentId(@Param("assessmentId") Long assessmentId);

    @Query("SELECT AVG(ar.percentage) FROM AssessmentResult ar WHERE ar.student.department.id = :departmentId")
    Double findAveragePercentageByDepartmentId(@Param("departmentId") Long departmentId);

    List<AssessmentResult> findByStudent_Id(Long studentId);
}
