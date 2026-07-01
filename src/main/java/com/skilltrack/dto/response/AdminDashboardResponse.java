package com.skilltrack.dto.response;

import lombok.*;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AdminDashboardResponse {
    private Long totalStudents;
    private Long totalFaculty;
    private Long totalSkills;
    private Long totalAssessments;
    private Double avgPlacementReadiness;
    private Double avgSkillScore;
    private Long totalAssessmentResults;

    private List<DeptStat> departmentStats;
    private List<SkillStat> topSkills;
    private List<StudentSummary> topPerformers;
    private List<UserSummary> recentUsers;

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class DeptStat {
        private Long departmentId;
        private String departmentName;
        private String code;
        private Long studentCount;
        private Double avgSkillScore;
        private Double avgPlacementReadiness;
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class SkillStat {
        private Long skillId;
        private String skillName;
        private String category;
        private String icon;
        private Long trackedByCount;
        private Double avgScore;
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class StudentSummary {
        private Long studentId;
        private String name;
        private String email;
        private String department;
        private Double skillScore;
        private Double placementReadiness;
        private Integer xpPoints;
        private Integer rank;
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class UserSummary {
        private Long userId;
        private String name;
        private String email;
        private String role;
        private boolean enabled;
        private String createdAt;
    }
}
