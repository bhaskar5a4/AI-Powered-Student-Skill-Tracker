package com.skilltrack.dto.response;

import com.skilltrack.enums.AssessmentType;
import com.skilltrack.enums.DifficultyLevel;
import lombok.*;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AssessmentListResponse {
    private Long id;
    private String title;
    private String description;
    private AssessmentType type;
    private String typeLabel;
    private DifficultyLevel difficulty;
    private String difficultyLabel;
    private Integer durationMinutes;
    private Integer totalMarks;
    private Integer passingMarks;
    private Long questionCount;
    private List<String> skillNames;
    private boolean alreadyAttempted;
    private Double bestScore;
    private Boolean passed;
}
