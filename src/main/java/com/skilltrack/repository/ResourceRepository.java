package com.skilltrack.repository;

import com.skilltrack.entity.Resource;
import com.skilltrack.enums.ResourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {
    List<Resource> findByActiveTrueOrderByCreatedAtDesc();
    List<Resource> findByCreatedBy_IdOrderByCreatedAtDesc(Long userId);
    List<Resource> findByTypeAndActiveTrueOrderByCreatedAtDesc(ResourceType type);
    List<Resource> findBySkill_IdAndActiveTrueOrderByCreatedAtDesc(Long skillId);
    long countByCreatedBy_Id(Long userId);
}
