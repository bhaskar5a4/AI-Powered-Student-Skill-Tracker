package com.skilltrack.repository;

import com.skilltrack.entity.CompanyDrive;
import com.skilltrack.enums.DriveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompanyDriveRepository extends JpaRepository<CompanyDrive, Long> {
    List<CompanyDrive> findAllByOrderByVisitDateAsc();
    long countByStatus(DriveStatus status);
}
