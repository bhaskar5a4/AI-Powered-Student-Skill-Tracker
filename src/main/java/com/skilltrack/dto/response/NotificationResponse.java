package com.skilltrack.dto.response;

import com.skilltrack.enums.NotificationType;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NotificationResponse {
    private Long id;
    private String title;
    private String message;
    private NotificationType type;
    private String typeLabel;
    private boolean read;
    private String actionUrl;
    private LocalDateTime createdAt;
}
