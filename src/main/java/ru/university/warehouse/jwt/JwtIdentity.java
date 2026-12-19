package ru.university.warehouse.jwt;

import ru.university.warehouse.model.User;

public record JwtIdentity(Long accountId, String username, String sessionKey) {
    public boolean matches(User user) {
        return user.isEnabled() && accountId.equals(user.getId()) && username.equals(user.getUsername())
                && sessionKey.equals(user.getSessionKey());
    }
}
