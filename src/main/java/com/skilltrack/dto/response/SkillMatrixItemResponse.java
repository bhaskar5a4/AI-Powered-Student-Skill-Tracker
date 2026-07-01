package com.skilltrack.dto.response;

import com.skilltrack.enums.SkillCategory;
import com.skilltrack.enums.SkillLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SkillMatrixItemResponse {

    private Long studentSkillId;
    private Long skillId;
    private String skillName;
    private SkillCategory category;
    private String categoryLabel;
    private String icon;
    private String color;

    private SkillLevel level;
    private String levelLabel;

    private Integer proficiencyScore;
    private Integer progressPercentage;
    private Integer assessmentCount;
    private LocalDateTime lastAssessed;

    // Derived
    private String trend;           // UP / DOWN / STABLE
    private Integer previousScore;
}
