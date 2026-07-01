package com.skilltrack.repository;

import com.skilltrack.entity.Skill;
import com.skilltrack.enums.SkillCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SkillRepository extends JpaRepository<Skill, Long> {

    List<Skill> findByCategory(SkillCategory category);

    List<Skill> findByActiveTrue();

    List<Skill> findByCategoryAndActiveTrue(SkillCategory category);

    boolean existsByName(String name);
}
