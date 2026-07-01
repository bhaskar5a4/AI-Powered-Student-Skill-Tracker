package com.skilltrack.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RecommendationResponse {
    private Long id;
    private String type;
    private String title;
    private String description;
    private String resourceUrl;
    private String priority;
    private boolean completed;
    private String skillName;
    private String skillIcon;
    private LocalDateTime createdAt;
}
