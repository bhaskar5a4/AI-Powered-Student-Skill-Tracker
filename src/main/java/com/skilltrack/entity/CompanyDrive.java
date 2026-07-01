package com.skilltrack.entity;

import com.skilltrack.enums.DriveStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "company_drives")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyDrive {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String companyName;

    private String jobRole;

    private LocalDate visitDate;

    private String packageRange;

    private Double minCgpa;

    private String allowedBranches;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 500)
    private String jdUrl;

    @Column(length = 500)
    private String companyWebsiteUrl;

    @Column(length = 500)
    private String applyUrl;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private DriveStatus status = DriveStatus.UPCOMING;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "drive_required_skills",
        joinColumns = @JoinColumn(name = "drive_id"),
        inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    @Builder.Default
    private Set<Skill> requiredSkills = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id")
    private User createdBy;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
