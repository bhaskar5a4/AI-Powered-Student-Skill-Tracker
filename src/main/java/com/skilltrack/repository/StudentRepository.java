package com.skilltrack.repository;

import com.skilltrack.entity.Department;
import com.skilltrack.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUser_Email(String email);

    Optional<Student> findByUser_Id(Long userId);

    Optional<Student> findByRegistrationNumber(String registrationNumber);

    List<Student> findByDepartment(Department department);

    List<Student> findByDepartment_Id(Long departmentId);

    @Query("SELECT s FROM Student s ORDER BY s.totalXpPoints DESC")
    List<Student> findAllOrderByXpDesc();

    @Query("SELECT s FROM Student s WHERE s.placementReadiness >= :threshold ORDER BY s.placementReadiness DESC")
    List<Student> findPlacementReady(@Param("threshold") Double threshold);

    @Query("SELECT s FROM Student s WHERE s.skillScore < :threshold")
    List<Student> findWeakStudents(@Param("threshold") Double threshold);

    @Query("SELECT s FROM Student s ORDER BY s.skillScore DESC")
    List<Student> findTopPerformers();

    @Query("SELECT AVG(s.skillScore) FROM Student s WHERE s.department.id = :departmentId")
    Double findAverageSkillScoreByDepartment(@Param("departmentId") Long departmentId);

    @Query("SELECT COUNT(s) FROM Student s WHERE s.department.id = :departmentId")
    long countByDepartmentId(@Param("departmentId") Long departmentId);

    @Query("SELECT AVG(s.placementReadiness) FROM Student s")
    Double findOverallAveragePlacementReadiness();
}
