package ru.university.warehouse.dto;

import java.math.BigDecimal;
import ru.university.warehouse.model.ClothesStatus;

public record ReportProduct(Long id, String title, String category, String supplier,
                            BigDecimal price, String size, Integer quantity, ClothesStatus status) {
}
