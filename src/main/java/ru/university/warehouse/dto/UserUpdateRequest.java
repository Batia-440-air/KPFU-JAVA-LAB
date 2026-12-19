package ru.university.warehouse.dto;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.university.warehouse.validation.BcryptPassword;

public record UserUpdateRequest(
        @NotBlank @Size(max = 255) String username,
        @Size(min = 1) Set<@NotBlank String> role,
        @BcryptPassword String password,
        Boolean enabled) {
}
