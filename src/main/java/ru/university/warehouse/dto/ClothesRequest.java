package ru.university.warehouse.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ru.university.warehouse.model.Supplier;

public record ClothesRequest(
        @NotBlank(message = "Укажите название товара") String title,
        @NotBlank(message = "Укажите размер") String size,
        @NotNull @Min(value = 0, message = "Остаток не может быть отрицательным") Integer quantity,
        @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal price,
        Supplier supplier,
        Long categoryId,
        @Min(0) Integer minStockQuantity) {
    public ClothesRequest(String title, String size, Integer quantity, BigDecimal price, Supplier supplier,
            Long categoryId) {
        this(title, size, quantity, price, supplier, categoryId, null);
    }
}
