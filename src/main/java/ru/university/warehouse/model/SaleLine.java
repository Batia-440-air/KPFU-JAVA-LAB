package ru.university.warehouse.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SaleLine {
    @Column(nullable = false)
    private Long productId;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false)
    private int quantity;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;
    @Column(nullable = false, precision = 28, scale = 2)
    private BigDecimal lineTotal;

    public SaleLine(Clothes item, int quantity) {
        productId = item.getId();
        title = item.getTitle();
        this.quantity = quantity;
        unitPrice = item.getPrice();
        lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
