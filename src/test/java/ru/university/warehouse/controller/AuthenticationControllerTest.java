package ru.university.warehouse.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import ru.university.warehouse.dto.ChangePasswordRequest;
import ru.university.warehouse.dto.LoginRequest;
import ru.university.warehouse.dto.LoginResponse;
import ru.university.warehouse.dto.UserDto;
import ru.university.warehouse.dto.UserLoggedDto;
import ru.university.warehouse.model.User;
import ru.university.warehouse.service.AuthService;
import ru.university.warehouse.service.UserService;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private UserService userService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthenticationController controller;

    private UserLoggedDto loggedManager;
    private UserDto managerDto;

    @BeforeEach
    void setUp() {
        loggedManager = new UserLoggedDto("manager", Set.of("MANAGER"), Set.of("CLOTHES:READ", "CLOTHES:WRITE"));
        managerDto = new UserDto(2L, "manager", "{hash}manager", Set.of("MANAGER"), Set.of("CLOTHES:READ"));
    }

    @Test
    @DisplayName("login: должен вызывать authService.login и возвращать его ответ")
    void login_ShouldDelegateToAuthService() {
        LoginRequest request = new LoginRequest("admin", "admin");
        ResponseEntity<LoginResponse> expected = ResponseEntity.ok(new LoginResponse(true, "[ADMIN]"));
        when(authService.login(request)).thenReturn(expected);

        ResponseEntity<LoginResponse> result = controller.login(request);

        assertSame(expected, result);
        verify(authService).login(request);
    }

    @Test
    @DisplayName("refresh: без cookie refresh_token должен возвращать 404 и не вызывать сервис")
    void refresh_WhenNoCookie_ShouldReturn404() {
        ResponseEntity<LoginResponse> result = controller.refreshToken(null);

        assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("refresh: с cookie должен вызывать authService.refresh")
    void refresh_WhenCookiePresent_ShouldDelegateToAuthService() {
        ResponseEntity<LoginResponse> expected = ResponseEntity.ok(new LoginResponse(true, "[ADMIN]"));
        when(authService.refresh("refresh-jwt")).thenReturn(expected);

        ResponseEntity<LoginResponse> result = controller.refreshToken("refresh-jwt");

        assertSame(expected, result);
        verify(authService).refresh("refresh-jwt");
    }

    @Test
    @DisplayName("logout: должен вызывать authService.logout для текущего пользователя")
    void logout_ShouldDelegateToAuthService() {
        User user = User.builder().id(2L).username("manager").password("x").build();
        ResponseEntity<LoginResponse> expected = ResponseEntity.ok(new LoginResponse(false, "Выход выполнен"));
        when(authService.logout(user)).thenReturn(expected);

        ResponseEntity<LoginResponse> result = controller.logout(user);

        assertSame(expected, result);
        verify(authService).logout(user);
    }

    @Test
    @DisplayName("info: должен возвращать 200 и данные текущего пользователя")
    void userLoggedInfo_ShouldReturnCurrentUser() {
        when(authService.getUserLoggedInfo()).thenReturn(loggedManager);

        ResponseEntity<UserLoggedDto> result = controller.userLoggedInfo();

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("manager", result.getBody().username());
        assertEquals(Set.of("MANAGER"), result.getBody().role());
    }

    @Test
    @DisplayName("change_password: если новый пароль и подтверждение не совпадают — 400")
    void changePassword_WhenConfirmationDiffers_ShouldReturn400() {
        ChangePasswordRequest request = new ChangePasswordRequest("manager", "newPassword1", "otherPassword1");

        ResponseEntity<String> result = controller.changePassword(request);

        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("change_password: при верном текущем пароле должен сохранить новый и вернуть 200")
    void changePassword_WhenCurrentPasswordCorrect_ShouldUpdate() {
        ChangePasswordRequest request = new ChangePasswordRequest("manager", "newPassword1", "newPassword1");
        when(authService.getUserLoggedInfo()).thenReturn(loggedManager);
        when(userService.getUser("manager")).thenReturn(managerDto);
        when(passwordEncoder.matches("manager", "{hash}manager")).thenReturn(true);

        ResponseEntity<String> result = controller.changePassword(request);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("пароль успешно изменен", result.getBody());
        ArgumentCaptor<UserDto> captor = ArgumentCaptor.forClass(UserDto.class);
        verify(userService).updateUser(org.mockito.ArgumentMatchers.eq(2L), captor.capture());
        assertEquals("newPassword1", captor.getValue().password());
        assertEquals("manager", captor.getValue().username());
        assertEquals(Set.of("MANAGER"), captor.getValue().role());
    }

    @Test
    @DisplayName("change_password: при неверном текущем пароле — 404 и пароль не меняется")
    void changePassword_WhenCurrentPasswordWrong_ShouldReturn404() {
        ChangePasswordRequest request = new ChangePasswordRequest("wrong", "newPassword1", "newPassword1");
        when(authService.getUserLoggedInfo()).thenReturn(loggedManager);
        when(userService.getUser("manager")).thenReturn(managerDto);
        when(passwordEncoder.matches("wrong", "{hash}manager")).thenReturn(false);

        ResponseEntity<String> result = controller.changePassword(request);

        assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
        verify(userService, never()).updateUser(anyLong(), any());
    }
}
