package ru.university.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import ru.university.warehouse.validation.BcryptPassword;

public record ChangePasswordRequest(
        @NotBlank(message = "Текущий пароль не может быть пустым") String currentPassword,

        @NotBlank(message = "Новый пароль не может быть пустым") @BcryptPassword String newPassword,

        @NotBlank(message = "Подтверждение пароля не может быть пустым") String confirmPassword) {
}
