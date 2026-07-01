package com.skilltrack.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

@Data
public class SubmitAssessmentRequest {

    @NotNull
    private Map<Long, String> answers; // questionId -> selectedOption (A/B/C/D)

    @Min(0)
    private Integer timeTakenMinutes;
}
