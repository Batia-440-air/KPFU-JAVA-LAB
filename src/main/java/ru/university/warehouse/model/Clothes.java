package ru.university.warehouse.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Товар на складе магазина детской одежды. */
@Entity
@Table(name = "clothes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Clothes {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String title; // название, например "Футболка детская"
    @ManyToOne
    @JoinColumn(name = "category_id")
    private ClothesCategory category;
    @Column(nullable = false)
    private String size; // размер по росту, например "104"
    @Column(nullable = false)
    private Integer quantity; // количество на складе, шт.
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal price; // цена за штуку
    private Integer minStockQuantity;
    @ManyToOne
    @JoinColumn(name = "supplier_id")
    private Supplier supplier; // поставщик
    private String photoUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClothesStatus status;

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
        status = quantity > 0 ? ClothesStatus.IN_STOCK : ClothesStatus.OUT_OF_STOCK;
    }

    public static final int DEFAULT_MIN_STOCK = 5;

    public int getEffectiveMinStockQuantity() {
        return minStockQuantity == null ? DEFAULT_MIN_STOCK : minStockQuantity;
    }
}
