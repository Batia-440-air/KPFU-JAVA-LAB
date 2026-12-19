package ru.university.warehouse.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.BatchSize;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "sales", indexes = @Index(name = "idx_warehouse_sale_time", columnList = "sold_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Sale {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Store store;
    @Column(nullable = false)
    private String cashier;
    @Column(nullable = false, unique = true)
    private UUID operationId;
    @Column(name = "sold_at", nullable = false)
    private Instant soldAt;
    @Column(nullable = false, precision = 28, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;
    @ElementCollection
    @CollectionTable(name = "sale_items", joinColumns = @JoinColumn(name = "sale_id"))
    @OrderColumn(name = "line_index")
    @BatchSize(size = 32)
    private List<SaleLine> items = new ArrayList<>();

    public Sale(Store store, String cashier, UUID operationId) {
        this.store = store;
        this.cashier = cashier;
        this.operationId = operationId;
        soldAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void add(Clothes item, int quantity) {
        SaleLine line = new SaleLine(item, quantity);
        items.add(line);
        totalAmount = totalAmount.add(line.getLineTotal());
    }
}
