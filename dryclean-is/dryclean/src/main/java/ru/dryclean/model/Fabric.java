package ru.dryclean.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Ткань и рекомендации по уходу за ней.
 */
@Entity
@Table(name = "fabrics")
@Getter
@Setter
@NoArgsConstructor
public class Fabric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "care_recommendations", length = 2000)
    private String careRecommendations;
}
