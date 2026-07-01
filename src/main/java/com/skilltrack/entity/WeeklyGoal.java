package com.skilltrack.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "weekly_goals")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WeeklyGoal {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private LocalDate weekStart;

    @Column(nullable = false)
    private LocalDate weekEnd;

    // Targets students should hit by end of the week
    @Column(nullable = false) @Builder.Default
    private Integer targetLeetcodeProblems = 30;

    @Column(nullable = false) @Builder.Default
    private Integer targetGithubRepos = 5;

    @Column(nullable = false) @Builder.Default
    private Double targetSkillScore = 60.0;

    @Column(nullable = false) @Builder.Default
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp @Column(updatable = false)
    private LocalDateTime createdAt;
}
