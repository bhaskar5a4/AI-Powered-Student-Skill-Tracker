package com.skilltrack.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StudentProfileResponse {

    // ── User info ────────────────────────────────────────────────
    private Long userId;
    private Long studentId;
    private String name;
    private String email;
    private String profilePicture;
    private String phoneNumber;

    // ── Academic info ────────────────────────────────────────────
    private String registrationNumber;
    private String department;
    private Long departmentId;
    private String batch;
    private Integer currentSemester;
    private Double cgpa;

    // ── Social links ─────────────────────────────────────────────
    private String linkedinUrl;
    private String githubUrl;
    private String resumeUrl;
    private String portfolioUrl;

    // ── Gamification ─────────────────────────────────────────────
    private Integer totalXpPoints;
    private Integer globalRank;
    private Integer streakDays;

    // ── Analytics ────────────────────────────────────────────────
    private Double placementReadiness;
    private Double skillScore;
    private Integer completedAssessments;
    private Integer totalSkillsTracked;

    // ── Profile flags ────────────────────────────────────────────
    private boolean resumeUploaded;
    private boolean linkedinConnected;
    private boolean githubConnected;
    private Integer profileCompletionPercent;

    // ── Badges ───────────────────────────────────────────────────
    private List<StudentDashboardResponse.BadgeSummary> badges;

    private LocalDateTime memberSince;
}
