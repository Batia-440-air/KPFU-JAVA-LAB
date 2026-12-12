package ru.university.warehouse.model;

import java.math.BigDecimal;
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

    @Column(nullable = false)
    private LocalDate receiptDate;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JsonIgnore
    private User createdBy;

    @OneToMany(mappedBy = "receipt", cascade = CascadeType.ALL)
    private List<ReceiptItem> items = new ArrayList<>();

    @Column(nullable = false, precision = 24, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    public GoodsReceipt(Supplier supplier, LocalDate receiptDate, User createdBy) {
        this.supplier = supplier;
        this.receiptDate = receiptDate;
        this.createdBy = createdBy;
    }

    public void addItem(Clothes clothes, int quantity) {
        ReceiptItem line = new ReceiptItem(this, clothes, quantity);
        items.add(line);
        totalAmount = totalAmount.add(line.getLineTotal());
    }

    public String getUserNameCreatedBy() {
        return createdBy.getUsername();
    }
}
