package ru.university.warehouse.dto;

import java.math.BigDecimal;

import ru.university.warehouse.model.ClothesStatus;
import ru.university.warehouse.model.Supplier;

public record ClothesResponse(
    Long id,
    String title,
    String size,
    Integer quantity,
    BigDecimal price,
    Supplier supplier,
    ClothesStatus status,
    Long categoryId,
    String categoryName,
    String photoUrl,
    int minStockQuantity
) {
    public ClothesResponse(Long id, String title, String size, Integer quantity, BigDecimal price, Supplier supplier,
            ClothesStatus status, Long categoryId, String categoryName, String photoUrl) {
        this(id, title, size, quantity, price, supplier, status, categoryId, categoryName, photoUrl,
                ru.university.warehouse.model.Clothes.DEFAULT_MIN_STOCK);
    }
}
