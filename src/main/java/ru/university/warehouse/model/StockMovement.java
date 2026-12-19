package ru.university.warehouse.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "stock_movements", indexes = {
        @Index(name = "idx_warehouse_movement_time", columnList = "occurred_at"),
        @Index(name = "idx_warehouse_movement_product", columnList = "product_id, occurred_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private UUID operationId;
    @Column(name = "product_id", nullable = false)
    private Long productId;
    @Column(nullable = false)
    private String title;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockMovementType type;
    @Column(nullable = false)
    private int quantity;
    @Column(nullable = false)
    private int beforeQuantity;
    @Column(nullable = false)
    private int afterQuantity;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;
    @Column(nullable = false)
    private String source;

    public StockMovement(UUID operationId, Clothes product, StockMovementType type,
            int before, int after, Instant occurredAt, String source) {
        this.operationId = operationId;
        this.productId = product.getId();
        this.title = product.getTitle();
        this.type = type;
        this.beforeQuantity = before;
        this.afterQuantity = after;
        this.quantity = Math.abs(after - before);
        this.occurredAt = occurredAt.truncatedTo(ChronoUnit.MICROS);
        this.source = source;
    }
}
