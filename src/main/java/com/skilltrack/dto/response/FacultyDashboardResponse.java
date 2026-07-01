package com.skilltrack.dto.response;

import lombok.*;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FacultyDashboardResponse {
    private String facultyName;
    private String department;
    private String designation;

    private Integer totalStudents;
    private Double avgSkillScore;
    private Double avgPlacementReadiness;
    private Long totalAssessmentsCreated;
    private Integer weakStudentsCount;   // skillScore < 50
    private Integer topStudentsCount;    // skillScore >= 75

    private List<StudentSummary> topStudents;
    private List<StudentSummary> weakStudents;
    private List<AssessmentStat> assessmentStats;

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class StudentSummary {
        private Long studentId;
        private String name;
        private String registrationNumber;
        private String batch;
        private Double skillScore;
        private Double placementReadiness;
        private Integer completedAssessments;
        private Integer totalXp;
        private Integer rank;
    }

    @Data @Builder @AllArgsConstructor @NoArgsConstructor
    public static class AssessmentStat {
        private Long assessmentId;
        private String title;
        private String type;
        private String difficulty;
        private Long attemptCount;
        private Double avgScore;
        private Long passCount;
    }
}
