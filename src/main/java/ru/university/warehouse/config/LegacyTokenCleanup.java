package ru.university.warehouse.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ru.university.warehouse.model.TokenType;
import ru.university.warehouse.repository.TokenRepository;

@Slf4j
@Component
@RequiredArgsConstructor
public class LegacyTokenCleanup implements ApplicationRunner {
    private final TokenRepository tokens;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int deleted = tokens.deleteLegacyTokens(TokenType.REFRESH);
        if (deleted > 0) {
            log.info("Удалено записей старого формата токенов: {}", deleted);
        }
    }
}
