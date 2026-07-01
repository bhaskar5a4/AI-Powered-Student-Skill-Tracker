package com.skilltrack.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StudentDashboardResponse {

    // ── Top stat cards ───────────────────────────────────────────
    private Integer totalSkills;
    private Double skillScore;
    private Double placementReadiness;
    private Integer completedAssessments;
    private Integer rank;
    private Integer streakDays;
    private Integer xpPoints;

    // ── Student info ─────────────────────────────────────────────
    private String studentName;
    private String registrationNumber;
    private String department;
    private String batch;
    private Integer currentSemester;
    private Double cgpa;

    // ── Chart data ───────────────────────────────────────────────
    private List<RadarPoint> radarChartData;
    private List<WeeklyPoint> weeklyProgress;
    private PlacementBreakdown placementBreakdown;

    // ── Lists ────────────────────────────────────────────────────
    private List<SkillMatrixItemResponse> topSkills;
    private List<BadgeSummary> recentBadges;
    private List<LeaderboardEntryResponse> topLeaderboard;

    // ────────────────────────────────────────────────────────────
    // Nested value types
    // ────────────────────────────────────────────────────────────

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class RadarPoint {
        private String skill;
        private Integer score;
        private String category;
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class WeeklyPoint {
        private String label;
        private Integer score;
        private Integer xp;
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class PlacementBreakdown {
        private Double codingSkills;
        private Double aptitude;
        private Double communication;
        private Double assessmentsScore;
        private Double profileCompletion;
        private Double overall;
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class BadgeSummary {
        private String name;
        private String icon;
        private String rarity;
        private String earnedAt;
    }
}
