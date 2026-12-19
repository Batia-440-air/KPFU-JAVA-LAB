package ru.university.warehouse.dto;

import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import ru.university.warehouse.validation.BcryptPassword;

public record UserCreateRequest(
        @NotBlank @Size(max = 255) String username,
        @NotEmpty Set<@NotBlank String> role,
        @NotBlank @BcryptPassword String password) {
}
