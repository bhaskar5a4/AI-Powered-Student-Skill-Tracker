package com.skilltrack.dto.response;

import com.skilltrack.enums.AssessmentType;
import com.skilltrack.enums.DifficultyLevel;
import lombok.*;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AssessmentDetailResponse {
    private Long id;
    private String title;
    private String description;
    private AssessmentType type;
    private DifficultyLevel difficulty;
    private Integer durationMinutes;
    private Integer totalMarks;
    private Integer passingMarks;
    private List<QuestionDto> questions;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class QuestionDto {
        private Long id;
        private String questionText;
        private String optionA;
        private String optionB;
        private String optionC;
        private String optionD;
        private Integer marks;
        private DifficultyLevel difficulty;
    }
}
