package ru.dryclean.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Филиал (пункт приёма) химчистки.
 */
@Entity
@Table(name = "branches")
@Getter
@Setter
@NoArgsConstructor
public class Branch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String address;

    @Column(name = "opening_hours", nullable = false, length = 100)
    private String openingHours;

    @Column(nullable = false, length = 20)
    private String phone;
}
