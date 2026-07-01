package com.skilltrack.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Column(unique = true, length = 20)
    private String registrationNumber;

    @Column(length = 20)
    private String batch;

    @Column
    private Integer currentSemester;

    @Column
    private Double cgpa;

    @Column(length = 255)
    private String linkedinUrl;

    @Column(length = 255)
    private String githubUrl;

    @Column(length = 255)
    private String resumeUrl;

    @Column(length = 255)
    private String portfolioUrl;

    // ── Gamification ──────────────────────────────────────────────────────────
    @Column(nullable = false) @Builder.Default
    private Integer totalXpPoints = 0;

    @Column(nullable = false) @Builder.Default
    private Integer streakDays = 0;

    @Column(nullable = false) @Builder.Default
    private Integer globalRank = 0;

    // ── Analytics ─────────────────────────────────────────────────────────────
    @Column(nullable = false) @Builder.Default
    private Double placementReadiness = 0.0;

    @Column(nullable = false) @Builder.Default
    private Double skillScore = 0.0;

    @Column(nullable = false) @Builder.Default
    private Integer completedAssessments = 0;

    @Column(nullable = false) @Builder.Default
    private Integer totalSkillsTracked = 0;

    // ── Profile completion ─────────────────────────────────────────────────────
    @Column(nullable = false) @Builder.Default
    private boolean resumeUploaded = false;

    @Column(nullable = false) @Builder.Default
    private boolean linkedinConnected = false;

    @Column(nullable = false) @Builder.Default
    private boolean githubConnected = false;

    // ── Platform usernames ─────────────────────────────────────────────────────
    @Column(length = 100)
    private String leetcodeUsername;

    @Column(length = 100)
    private String hackerrankUsername;

    @Column(length = 100)
    private String codechefUsername;

    @Column(length = 100)
    private String githubUsername;

    // ── LeetCode cached stats ──────────────────────────────────────────────────
    @Column @Builder.Default
    private Integer lcTotalSolved = 0;

    @Column @Builder.Default
    private Integer lcEasySolved = 0;

    @Column @Builder.Default
    private Integer lcMediumSolved = 0;

    @Column @Builder.Default
    private Integer lcHardSolved = 0;

    @Column
    private Integer lcRanking;

    // ── GitHub cached stats ────────────────────────────────────────────────────
    @Column @Builder.Default
    private Integer ghPublicRepos = 0;

    @Column(length = 60)
    private String ghTopLanguage;

    @Column @Builder.Default
    private Integer ghFollowers = 0;

    // ── HackerRank cached stats ────────────────────────────────────────────────
    @Column @Builder.Default
    private Integer hrTotalSolved = 0;

    @Column(length = 255)
    private String hrTopBadge;   // e.g. "Python ★★★★★"

    // ── CodeChef cached stats ──────────────────────────────────────────────────
    @Column
    private Integer ccRating;

    @Column(length = 20)
    private String ccStars;

    @Column @Builder.Default
    private Integer ccProblemsSolved = 0;

    private LocalDateTime platformSyncedAt;

    @Column(length = 100)
    private String targetRole;

    // ── Weekly performance ─────────────────────────────────────────────────────
    @Column
    private Integer lastWeeklyScore;

    @Column(columnDefinition = "TEXT")
    private String lastWeeklyFeedback;

    @Column
    private java.time.LocalDate lastWeeklyScoreDate;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}

