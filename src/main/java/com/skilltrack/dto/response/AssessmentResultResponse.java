package com.skilltrack.dto.response;

import com.skilltrack.enums.AssessmentType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AssessmentResultResponse {
    private Long resultId;
    private Long assessmentId;
    private String assessmentTitle;
    private AssessmentType assessmentType;
    private Integer score;
    private Integer totalMarks;
    private Double percentage;
    private Double accuracy;
    private boolean passed;
    private Integer xpEarned;
    private Integer timeTakenMinutes;
    private LocalDateTime submittedAt;
    private List<QuestionResultDto> questionResults;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class QuestionResultDto {
        private Long questionId;
        private String questionText;
        private String optionA;
        private String optionB;
        private String optionC;
        private String optionD;
        private String selectedOption;
        private String correctOption;
        private boolean isCorrect;
        private String explanation;
        private Integer marks;
    }

    // Lightweight summary used in result history
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Summary {
        private Long resultId;
        private Long assessmentId;
        private String assessmentTitle;
        private AssessmentType assessmentType;
        private String difficultyLabel;
        private Integer score;
        private Integer totalMarks;
        private Double percentage;
        private boolean passed;
        private Integer xpEarned;
        private Integer timeTakenMinutes;
        private LocalDateTime submittedAt;
    }
}
