package ru.university.warehouse.jwt;

import java.util.Optional;
import ru.university.warehouse.model.Token;
import ru.university.warehouse.model.TokenType;
import ru.university.warehouse.model.User;

public interface JwtTokenProvider {
    Token issue(TokenType type, long lifetimeSeconds, User user);
    Optional<JwtIdentity> read(String value, TokenType type);
}
