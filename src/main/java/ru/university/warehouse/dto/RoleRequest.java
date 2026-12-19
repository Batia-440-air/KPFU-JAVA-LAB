package ru.university.warehouse.dto;

import java.util.Set;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record RoleRequest(
        @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{0,63}") String title,
        @NotNull Set<@NotNull @Positive Long> permissionIds) {
}
