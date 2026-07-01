package com.skilltrack.repository;

import com.skilltrack.entity.StudentSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {

    List<StudentSkill> findByStudent_Id(Long studentId);

    List<StudentSkill> findByStudent_IdOrderByProficiencyScoreDesc(Long studentId);

    Optional<StudentSkill> findByStudent_IdAndSkill_Id(Long studentId, Long skillId);

    boolean existsByStudent_IdAndSkill_Id(Long studentId, Long skillId);

    @Query("SELECT AVG(ss.proficiencyScore) FROM StudentSkill ss WHERE ss.student.id = :studentId")
    Double findAverageProficiencyByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT COUNT(ss) FROM StudentSkill ss WHERE ss.student.id = :studentId")
    long countByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT ss FROM StudentSkill ss WHERE ss.student.id = :studentId AND ss.proficiencyScore < 50 ORDER BY ss.proficiencyScore ASC")
    List<StudentSkill> findWeakSkillsByStudentId(@Param("studentId") Long studentId);

    List<StudentSkill> findBySkill_Id(Long skillId);

    @Query("SELECT AVG(ss.proficiencyScore) FROM StudentSkill ss WHERE ss.skill.id = :skillId")
    Double findAverageProficiencyBySkillId(@Param("skillId") Long skillId);
}
