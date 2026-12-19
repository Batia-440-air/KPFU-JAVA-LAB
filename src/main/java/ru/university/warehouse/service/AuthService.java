package ru.university.warehouse.service;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ru.university.warehouse.dto.LoginRequest;
import ru.university.warehouse.dto.LoginResponse;
import ru.university.warehouse.dto.UserLoggedDto;
import ru.university.warehouse.jwt.JwtTokenProvider;
import ru.university.warehouse.jwt.TokenHash;
import ru.university.warehouse.mapper.UserMapper;
import ru.university.warehouse.model.Role;
import ru.university.warehouse.model.Token;
import ru.university.warehouse.model.TokenType;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.TokenRepository;
import ru.university.warehouse.repository.UserRepository;
import ru.university.warehouse.util.CookieUtil;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {
    @Value("${app.jwt.access_token.duration.second}")
    private long accessSeconds;
    @Value("${app.jwt.refresh_token.duration.second}")
    private long refreshSeconds;
    private final UserRepository users;
    private final TokenRepository tokens;
    private final JwtTokenProvider provider;
    private final CookieUtil cookies;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public ResponseEntity<LoginResponse> login(LoginRequest request) {
        User user = users.findAccountForLogin(request.username()).orElseThrow(AuthService::invalidCredentials);
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        tokens.deleteByUser(user);
        user.setSessionKey(UUID.randomUUID().toString());
        Set<String> roles = roleNames(user);
        Token refresh = provider.issue(TokenType.REFRESH, refreshSeconds, user);
        Token access = provider.issue(TokenType.ACCESS, accessSeconds, user);
        tokens.save(new Token(TokenType.REFRESH, TokenHash.sha256(refresh.getValue()),
                refresh.getExpiryDate(), false, user));
        log.info("Пользователь {} вошёл в систему", user.getUsername());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.createAccessTokenCookie(access.getValue(), accessSeconds).toString(),
                        cookies.createRefreshTokenCookie(refresh.getValue(), refreshSeconds).toString())
                .body(new LoginResponse(true, roles.toString()));
    }

    @Transactional
    public ResponseEntity<LoginResponse> refresh(String value) {
        var identity = provider.read(value, TokenType.REFRESH).orElseThrow(AuthService::invalidRefresh);
        User user = users.findAccountForUpdate(identity.accountId()).filter(identity::matches)
                .orElseThrow(AuthService::invalidRefresh);
        if (!tokens.existsByValueAndTypeAndDisabledFalse(TokenHash.sha256(value), TokenType.REFRESH)) {
            throw invalidRefresh();
        }
        Set<String> roles = roleNames(user);
        Token access = provider.issue(TokenType.ACCESS, accessSeconds, user);
        log.info("Обновлён токен доступа пользователя {}", user.getUsername());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.createAccessTokenCookie(access.getValue(), accessSeconds).toString())
                .body(new LoginResponse(true, roles.toString()));
    }

    @Transactional
    public ResponseEntity<LoginResponse> logout(User principal) {
        users.findAccountForUpdate(principal.getId())
                .filter(user -> Objects.equals(user.getSessionKey(), principal.getSessionKey()))
                .ifPresent(user -> {
                    user.setSessionKey(null);
                    tokens.deleteByUser(user);
                    log.info("Пользователь {} вышел из системы", user.getUsername());
                });
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.deleteAccessTokenCookie().toString(),
                        cookies.deleteRefreshTokenCookie().toString())
                .body(new LoginResponse(false, "Выход выполнен"));
    }

    public UserLoggedDto getUserLoggedInfo() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return UserMapper.userToUserLoggedDto(user);
    }

    private static BadCredentialsException invalidCredentials() {
        return new BadCredentialsException("Неверные учётные данные");
    }

    private static BadCredentialsException invalidRefresh() {
        return new BadCredentialsException("Недействительный refresh-токен");
    }

    private Set<String> roleNames(User user) {
        return user.getRoles().stream().map(Role::getAuthority).collect(Collectors.toSet());
    }
}
