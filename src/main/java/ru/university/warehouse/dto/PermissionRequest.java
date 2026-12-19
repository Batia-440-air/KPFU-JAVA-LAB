package ru.university.warehouse.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PermissionRequest(
        @NotNull @Pattern(regexp = "[a-z][a-z0-9_]{0,63}") String permission,
        @NotNull @Pattern(regexp = "[a-z][a-z0-9_]{0,63}") String operation) {
}
