package ru.university.warehouse.dto;


public record LoginResponse(
        boolean isLogged,
        String roles
) {
}
