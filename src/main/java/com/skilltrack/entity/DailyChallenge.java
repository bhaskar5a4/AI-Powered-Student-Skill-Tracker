package com.skilltrack.entity;

import com.skilltrack.enums.DifficultyLevel;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_challenges")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 500)
    private String problemUrl;

    @Column(length = 50)
    private String platform;

    @Enumerated(EnumType.STRING)
    private DifficultyLevel difficulty;

    private String tags;

    @Column(columnDefinition = "TEXT")
    private String description;

    private LocalDate challengeDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "posted_by_id")
    private User postedBy;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
