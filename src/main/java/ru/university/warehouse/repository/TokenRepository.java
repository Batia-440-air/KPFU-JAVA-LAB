package ru.university.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.university.warehouse.model.Token;
import ru.university.warehouse.model.TokenType;
import ru.university.warehouse.model.User;

public interface TokenRepository extends JpaRepository<Token, Long> {
    boolean existsByValueAndTypeAndDisabledFalse(String value, TokenType type);
    void deleteByUser(User user);
}
