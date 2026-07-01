package com.skilltrack.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "assessment_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssessmentResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    private LocalDateTime startedAt;

    private LocalDateTime submittedAt;

    @Column(nullable = false)
    @Builder.Default
    private Integer score = 0;

    @Column(nullable = false)
    private Integer totalMarks;

    @Column(nullable = false)
    @Builder.Default
    private Double percentage = 0.0;

    @Column(nullable = false)
    @Builder.Default
    private Double accuracy = 0.0;

    @Column(nullable = false)
    @Builder.Default
    private Integer xpEarned = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer timeTakenMinutes = 0;

    @Column(nullable = false)
    @Builder.Default
    private boolean passed = false;

    // Stores JSON of {questionId: selectedOption}
    @Column(columnDefinition = "TEXT")
    private String answersJson;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
