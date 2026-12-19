package ru.university.warehouse.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.university.warehouse.dto.StockMovementRequest.Item;

public record SaleRequest(@NotNull @Positive Long storeId,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Item> items) {}
