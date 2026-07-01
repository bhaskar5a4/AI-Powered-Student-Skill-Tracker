package com.skilltrack.dto.request;

import com.skilltrack.enums.AssessmentType;
import com.skilltrack.enums.DifficultyLevel;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;
import java.util.Set;

@Data
public class CreateAssessmentRequest {

    @NotBlank
    private String title;

    private String description;

    @NotNull
    private AssessmentType type;

    @NotNull
    private DifficultyLevel difficulty;

    @Min(5)
    @Max(180)
    private Integer durationMinutes;

    private Set<Long> skillIds;

    @NotEmpty
    private List<QuestionRequest> questions;

    @Data
    public static class QuestionRequest {
        @NotBlank
        private String questionText;

        @NotBlank
        private String optionA;

        @NotBlank
        private String optionB;

        @NotBlank
        private String optionC;

        @NotBlank
        private String optionD;

        @NotBlank
        @Pattern(regexp = "[ABCD]")
        private String correctOption;

        private String explanation;

        @Min(1)
        private Integer marks = 1;

        private DifficultyLevel difficulty = DifficultyLevel.MEDIUM;
    }
}
