package ru.dryclean.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Позиция заказа — вещь, сданная в чистку, и выбранная услуга.
 */
@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id")
    private CleaningService service;

    @Column(name = "garment_type", nullable = false, length = 100)
    private String garmentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fabric_id")
    private Fabric fabric;

    @Column(length = 50)
    private String colour;

    @Column(length = 500)
    private String defects;

    @Column(nullable = false)
    private int quantity;

    /** Цена услуги за единицу на момент оформления заказа. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;
}
