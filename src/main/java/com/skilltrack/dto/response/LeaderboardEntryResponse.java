package com.skilltrack.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LeaderboardEntryResponse {

    private Integer rank;
    private Long studentId;
    private String studentName;
    private String department;
    private String batch;
    private Integer xpPoints;
    private Double skillScore;
    private Integer completedAssessments;
    private Long badgeCount;
    private Double placementReadiness;
    private boolean isCurrentUser;
}
