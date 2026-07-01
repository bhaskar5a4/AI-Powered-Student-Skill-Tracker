package com.skilltrack.dto.request;

import com.skilltrack.enums.SkillLevel;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UpdateSkillRequest {

    @NotNull(message = "Skill level is required")
    private SkillLevel level;

    @NotNull(message = "Proficiency score is required")
    @Min(value = 0, message = "Score must be at least 0")
    @Max(value = 100, message = "Score cannot exceed 100")
    private Integer proficiencyScore;
}
