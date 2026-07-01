package com.skilltrack.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "badges")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Badge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 10)
    private String icon;

    @Column(nullable = false)
    @Builder.Default
    private Integer xpReward = 0;

    @Column(length = 50)
    private String category;

    // Criteria description (human-readable)
    @Column(columnDefinition = "TEXT")
    private String criteria;

    @Column(length = 20)
    private String rarity; // COMMON, RARE, EPIC, LEGENDARY
}
