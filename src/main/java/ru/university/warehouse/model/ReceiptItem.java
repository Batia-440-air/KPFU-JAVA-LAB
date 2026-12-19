package ru.university.warehouse.model;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "receipt_items")
@Getter
@NoArgsConstructor
public class ReceiptItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JsonIgnore
    private GoodsReceipt receipt;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JsonIgnore
    private Clothes clothes;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 24, scale = 2)
    private BigDecimal lineTotal;

    ReceiptItem(GoodsReceipt receipt, Clothes clothes, int quantity, BigDecimal unitPrice) {
        this.receipt = receipt;
        revise(clothes, quantity, unitPrice);
    }

    void revise(Clothes clothes, int quantity, BigDecimal unitPrice) {
        this.clothes = clothes;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getClothesId() {
        return clothes.getId();
    }
}
