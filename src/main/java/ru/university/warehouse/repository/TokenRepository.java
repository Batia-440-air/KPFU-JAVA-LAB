package ru.university.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import ru.university.warehouse.model.Token;
import ru.university.warehouse.model.TokenType;
import ru.university.warehouse.model.User;

public interface TokenRepository extends JpaRepository<Token, Long> {
    boolean existsByValueAndTypeAndDisabledFalse(String value, TokenType type);
    void deleteByUser(User user);

    @Modifying
    @Query("delete from Token t where t.type is null or t.type <> :refresh or length(t.value) <> 64")
    int deleteLegacyTokens(TokenType refresh);
}
