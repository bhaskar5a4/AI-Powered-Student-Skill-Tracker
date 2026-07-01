package com.skilltrack.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @Size(max = 255)
    private String linkedinUrl;

    @Size(max = 255)
    private String githubUrl;

    @Size(max = 255)
    private String portfolioUrl;

    @Size(max = 15)
    private String phoneNumber;

    private Double cgpa;

    private Integer currentSemester;
}
