package com.skilltrack.entity;

import com.skilltrack.enums.SkillLevel;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_skills",
       uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "skill_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SkillLevel level = SkillLevel.BEGINNER;

    @Column(nullable = false)
    @Builder.Default
    private Integer proficiencyScore = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer progressPercentage = 0;

    private LocalDateTime lastAssessed;

    @Column(nullable = false)
    @Builder.Default
    private Integer assessmentCount = 0;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
