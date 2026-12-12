package ru.university.warehouse.service;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import ru.university.warehouse.dto.LoginRequest;
import ru.university.warehouse.dto.LoginResponse;
import ru.university.warehouse.dto.UserLoggedDto;
import ru.university.warehouse.jwt.JwtTokenProvider;
import ru.university.warehouse.mapper.UserMapper;
import ru.university.warehouse.model.Role;
import ru.university.warehouse.model.Token;
import ru.university.warehouse.model.TokenType;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.TokenRepository;
import ru.university.warehouse.repository.UserRepository;
import ru.university.warehouse.util.CookieUtil;

@Service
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
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        User user = users.findByUsername(request.username()).orElseThrow();
        tokens.deleteByUser(user);
        Set<String> roles = roleNames(user);
        Token refresh = provider.generateRefreshToken(refreshSeconds, ChronoUnit.SECONDS, user);
        refresh.setUser(user);
        Token access = accessToken(user, roles);
        tokens.saveAll(List.of(access, refresh));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.createAccessTokenCookie(access.getValue(), accessSeconds).toString(),
                        cookies.createRefreshTokenCookie(refresh.getValue(), refreshSeconds).toString())
                .body(new LoginResponse(true, roles.toString()));
    }

    @Transactional
    public ResponseEntity<LoginResponse> refresh(String value) {
        if (!provider.validateToken(value) || !tokens.existsByValueAndTypeAndDisabledFalse(value, TokenType.REFRESH)) {
            throw new BadCredentialsException("Недействительный refresh-токен");
        }
        User user = users.findByUsername(provider.getUsernameFromToken(value)).orElseThrow();
        Set<String> roles = roleNames(user);
        Token access = tokens.save(accessToken(user, roles));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.createAccessTokenCookie(access.getValue(), accessSeconds).toString())
                .body(new LoginResponse(true, roles.toString()));
    }

    @Transactional
    public ResponseEntity<LoginResponse> logout(User user) {
        tokens.deleteByUser(user);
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

    private Token accessToken(User user, Set<String> roles) {
        Token token = provider.generateAccessToken(Map.of("roles", roles), accessSeconds, ChronoUnit.SECONDS, user);
        token.setUser(user);
        return token;
    }

    private Set<String> roleNames(User user) {
        return user.getRoles().stream().map(Role::getAuthority).collect(Collectors.toSet());
    }
}
