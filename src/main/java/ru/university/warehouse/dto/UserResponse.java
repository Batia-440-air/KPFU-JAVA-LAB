package ru.university.warehouse.dto;

import java.util.Set;

public record UserResponse(Long id, String username, boolean enabled, Set<String> role, Set<String> permissions) {
}
