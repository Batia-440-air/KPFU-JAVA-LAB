package ru.university.warehouse.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import ru.university.warehouse.dto.LoginRequest;
import ru.university.warehouse.dto.LoginResponse;
import ru.university.warehouse.dto.UserLoggedDto;
import ru.university.warehouse.jwt.JwtTokenProvider;
import ru.university.warehouse.model.Permission;
import ru.university.warehouse.model.Role;
import ru.university.warehouse.model.Token;
import ru.university.warehouse.model.TokenType;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.TokenRepository;
import ru.university.warehouse.repository.UserRepository;
import ru.university.warehouse.util.CookieUtil;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private TokenRepository tokens;

    @Mock
    private JwtTokenProvider provider;

    @Mock
    private CookieUtil cookies;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService service;

    private User admin;
    private Token accessToken;
    private Token refreshToken;

    @BeforeEach
    void setUp() {
        // значения из application.yaml (в модульном тесте Spring их не подставляет)
        ReflectionTestUtils.setField(service, "accessSeconds", 300L);
        ReflectionTestUtils.setField(service, "refreshSeconds", 604800L);

        Permission read = Permission.builder().permission("clothes").operation("read").build();
        Role adminRole = Role.builder().id(3L).title("ADMIN").permissions(new HashSet<>(Set.of(read))).build();
        admin = User.builder().id(3L).username("admin").password("{hash}admin")
                .roles(new HashSet<>(Set.of(adminRole))).build();

        accessToken = new Token(TokenType.ACCESS, "access-jwt", LocalDateTime.now().plusMinutes(5), false, null);
        refreshToken = new Token(TokenType.REFRESH, "refresh-jwt", LocalDateTime.now().plusDays(7), false, null);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("login: должен проверить пароль, выдать два токена и поставить два cookie")
    void login_WhenCredentialsValid_ShouldIssueTokensAndCookies() {
        when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(provider.generateRefreshToken(604800L, ChronoUnit.SECONDS, admin)).thenReturn(refreshToken);
        when(provider.generateAccessToken(anyMap(), eq(300L), eq(ChronoUnit.SECONDS), eq(admin))).thenReturn(accessToken);
        when(cookies.createAccessTokenCookie("access-jwt", 300L))
                .thenReturn(ResponseCookie.from("access_token", "access-jwt").build());
        when(cookies.createRefreshTokenCookie("refresh-jwt", 604800L))
                .thenReturn(ResponseCookie.from("refresh_token", "refresh-jwt").build());

        ResponseEntity<LoginResponse> response = service.login(new LoginRequest("admin", "admin"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().isLogged());
        assertEquals("[ADMIN]", response.getBody().roles());
        List<String> setCookie = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertEquals(2, setCookie.size());
        assertTrue(setCookie.get(0).startsWith("access_token=access-jwt"));
        assertTrue(setCookie.get(1).startsWith("refresh_token=refresh-jwt"));

        verify(authenticationManager).authenticate(new UsernamePasswordAuthenticationToken("admin", "admin"));
        // старые токены пользователя удаляются, новые привязываются к нему и сохраняются
        verify(tokens).deleteByUser(admin);
        verify(tokens).saveAll(List.of(accessToken, refreshToken));
        assertEquals(admin, accessToken.getUser());
        assertEquals(admin, refreshToken.getUser());
    }

    @Test
    @DisplayName("login: при неверном пароле должен пробросить BadCredentialsException и не выдавать токены")
    void login_WhenCredentialsInvalid_ShouldThrowAndNotIssueTokens() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> service.login(new LoginRequest("admin", "wrong")));

        verify(tokens, never()).deleteByUser(any());
        verify(tokens, never()).saveAll(any());
    }

    @Test
    @DisplayName("refresh: по действующему refresh-токену должен выдать новый access-токен")
    void refresh_WhenTokenValid_ShouldIssueNewAccessToken() {
        when(provider.validateToken("refresh-jwt")).thenReturn(true);
        when(tokens.existsByValueAndTypeAndDisabledFalse("refresh-jwt", TokenType.REFRESH)).thenReturn(true);
        when(provider.getUsernameFromToken("refresh-jwt")).thenReturn("admin");
        when(users.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(provider.generateAccessToken(anyMap(), anyLong(), any(), eq(admin))).thenReturn(accessToken);
        when(tokens.save(accessToken)).thenReturn(accessToken);
        when(cookies.createAccessTokenCookie("access-jwt", 300L))
                .thenReturn(ResponseCookie.from("access_token", "access-jwt").build());

        ResponseEntity<LoginResponse> response = service.refresh("refresh-jwt");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().isLogged());
        List<String> setCookie = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertEquals(1, setCookie.size());
        assertTrue(setCookie.get(0).startsWith("access_token=access-jwt"));
        verify(tokens).save(accessToken);
    }

    @Test
    @DisplayName("refresh: поддельный/просроченный токен должен приводить к BadCredentialsException")
    void refresh_WhenTokenInvalid_ShouldThrow() {
        when(provider.validateToken("fake")).thenReturn(false);

        BadCredentialsException exception = assertThrows(BadCredentialsException.class,
                () -> service.refresh("fake"));

        assertEquals("Недействительный refresh-токен", exception.getMessage());
        verify(tokens, never()).save(any());
    }

    @Test
    @DisplayName("refresh: токен, которого нет в базе (после logout), должен приводить к BadCredentialsException")
    void refresh_WhenTokenRevoked_ShouldThrow() {
        when(provider.validateToken("refresh-jwt")).thenReturn(true);
        when(tokens.existsByValueAndTypeAndDisabledFalse("refresh-jwt", TokenType.REFRESH)).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> service.refresh("refresh-jwt"));
        verify(users, never()).findByUsername(any());
    }

    @Test
    @DisplayName("logout: должен удалить токены, очистить контекст и стереть оба cookie")
    void logout_ShouldDeleteTokensAndClearCookies() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));
        when(cookies.deleteAccessTokenCookie()).thenReturn(ResponseCookie.from("access_token", "").maxAge(0).build());
        when(cookies.deleteRefreshTokenCookie()).thenReturn(ResponseCookie.from("refresh_token", "").maxAge(0).build());

        ResponseEntity<LoginResponse> response = service.logout(admin);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertFalse(response.getBody().isLogged());
        assertEquals("Выход выполнен", response.getBody().roles());
        assertEquals(2, response.getHeaders().get(HttpHeaders.SET_COOKIE).size());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(tokens).deleteByUser(admin);
    }

    @Test
    @DisplayName("getUserLoggedInfo: должен вернуть логин, роли и права текущего пользователя")
    void getUserLoggedInfo_ShouldReturnCurrentUser() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));

        UserLoggedDto result = service.getUserLoggedInfo();

        assertEquals("admin", result.username());
        assertEquals(Set.of("ADMIN"), result.role());
        assertEquals(Set.of("CLOTHES:READ"), result.permissions());
    }
}
