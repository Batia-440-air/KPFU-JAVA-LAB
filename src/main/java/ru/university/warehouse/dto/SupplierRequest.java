package ru.university.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplierRequest(@NotBlank @Size(max = 255) String name, @Size(max = 255) String phone) {
}
