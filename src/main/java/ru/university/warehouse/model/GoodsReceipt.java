package ru.university.warehouse.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "goods_receipts")
@Getter
@NoArgsConstructor
public class GoodsReceipt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Supplier supplier;

    // Накладная создаётся сразу с приходом товара на склад, поэтому по умолчанию ACCEPTED
    @Enumerated(EnumType.STRING)
    private ReceiptStatus status = ReceiptStatus.ACCEPTED;

    @Column(nullable = false)
    private LocalDate receiptDate;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JsonIgnore
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    @JsonIgnore
    private User approvedBy;

    private String decisionComment;

    @OneToMany(mappedBy = "receipt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReceiptItem> items = new ArrayList<>();

    @Column(nullable = false, precision = 24, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(updatable = false)
    private Instant createdAt = Instant.now();

    public GoodsReceipt(Supplier supplier, LocalDate receiptDate, User createdBy) {
        this.supplier = supplier;
        this.receiptDate = receiptDate;
        this.createdBy = createdBy;
    }

    public void addItem(Clothes clothes, int quantity) {
        addItem(clothes, quantity, clothes.getPrice());
    }

    private void addItem(Clothes clothes, int quantity, BigDecimal unitPrice) {
        ReceiptItem line = new ReceiptItem(this, clothes, quantity, unitPrice);
        items.add(line);
        totalAmount = totalAmount.add(line.getLineTotal());
    }

    public void revise(Supplier supplier, LocalDate receiptDate, Clothes clothes, int quantity) {
        BigDecimal unitPrice = items.stream()
                .filter(line -> clothes.getId().equals(line.getClothesId()))
                .map(ReceiptItem::getUnitPrice)
                .findFirst().orElseGet(clothes::getPrice);
        this.supplier = supplier;
        this.receiptDate = receiptDate;
        if (items.size() == 1) {
            ReceiptItem line = items.get(0);
            line.revise(clothes, quantity, unitPrice);
            totalAmount = line.getLineTotal();
        } else {
            items.clear();
            totalAmount = BigDecimal.ZERO;
            addItem(clothes, quantity, unitPrice);
        }
    }

    public boolean affectsStock() {
        // Накладные до добавления статуса тоже сразу увеличивали остаток.
        return status == null || status == ReceiptStatus.ACCEPTED;
    }

    public String getUserNameCreatedBy() {
        return createdBy.getUsername();
    }
}
