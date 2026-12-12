package ru.university.warehouse.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReceiptRequest(@NotNull Long supplierId, @NotNull LocalDate receiptDate,
                            @NotNull Long clothesId, @Positive int quantity) {
}
