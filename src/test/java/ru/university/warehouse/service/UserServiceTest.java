package ru.university.warehouse.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import ru.university.warehouse.dto.UserDto;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Permission;
import ru.university.warehouse.model.Role;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.RoleRepository;
import ru.university.warehouse.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private ru.university.warehouse.repository.TokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService service;

    private Role managerRole;
    private User manager;

    @BeforeEach
    void setUp() {
        Permission read = Permission.builder().permission("clothes").operation("read").build();
        Permission write = Permission.builder().permission("clothes").operation("write").build();
        managerRole = Role.builder().id(2L).title("MANAGER").permissions(new HashSet<>(Set.of(read, write))).build();
        manager = User.builder()
                .id(2L)
                .username("manager")
                .password("{hash}manager")
                .roles(new HashSet<>(Set.of(managerRole)))
                .build();
    }

    @Test
    @DisplayName("getUsers: должен возвращать всех пользователей с ролями и правами")
    void getUsers_ShouldReturnAllUsersAsDto() {
        when(userRepository.findAll()).thenReturn(List.of(manager));

        List<UserDto> result = service.getUsers();

        assertEquals(1, result.size());
        UserDto dto = result.get(0);
        assertEquals("manager", dto.username());
        assertEquals(Set.of("MANAGER"), dto.role());
        assertEquals(Set.of("CLOTHES:READ", "CLOTHES:WRITE"), dto.permissions());
    }

    @Test
    @DisplayName("create: должен шифровать пароль, находить роли и сохранять пользователя")
    void create_WhenRolesExist_ShouldEncodePasswordAndSave() {
        UserDto request = new UserDto(null, "kladovshik", "secret123", Set.of("MANAGER"), null);
        when(roleRepository.findByTitle("MANAGER")).thenReturn(Optional.of(managerRole));
        when(passwordEncoder.encode("secret123")).thenReturn("{hash}secret123");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserDto result = service.create(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("kladovshik", saved.getUsername());
        assertEquals("{hash}secret123", saved.getPassword());
        assertEquals(Set.of(managerRole), saved.getRoles());
        assertEquals(Set.of("MANAGER"), result.role());
    }

    @Test
    @DisplayName("create: без ролей пользователь создаётся с пустым набором ролей")
    void create_WhenNoRoles_ShouldSaveUserWithoutRoles() {
        UserDto request = new UserDto(null, "guest", "secret123", null, null);
        when(passwordEncoder.encode("secret123")).thenReturn("{hash}secret123");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserDto result = service.create(request);

        assertTrue(result.role().isEmpty());
        verify(roleRepository, never()).findByTitle(any());
    }

    @Test
    @DisplayName("create: должен выбрасывать ResourceNotFoundException, если роль не найдена")
    void create_WhenRoleNotFound_ShouldThrowException() {
        UserDto request = new UserDto(null, "kladovshik", "secret123", Set.of("DIRECTOR"), null);
        when(roleRepository.findByTitle("DIRECTOR")).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.create(request));

        assertEquals("Role not found: DIRECTOR", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("getUser(id): должен возвращать пользователя, если он найден")
    void getUserById_WhenExists_ShouldReturnDto() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(manager));

        UserDto result = service.getUser(2L);

        assertEquals(2L, result.id());
        assertEquals("manager", result.username());
    }

    @Test
    @DisplayName("getUser(id): должен выбрасывать ResourceNotFoundException, если пользователя нет")
    void getUserById_WhenNotExists_ShouldThrowException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.getUser(99L));

        assertEquals("User not found", exception.getMessage());
    }

    @Test
    @DisplayName("getUser(username): должен возвращать пользователя по логину")
    void getUserByUsername_WhenExists_ShouldReturnDto() {
        when(userRepository.findByUsername("manager")).thenReturn(Optional.of(manager));

        UserDto result = service.getUser("manager");

        assertEquals(2L, result.id());
        assertEquals("{hash}manager", result.password());
    }

    @Test
    @DisplayName("getUser(username): должен выбрасывать ResourceNotFoundException, если логина нет")
    void getUserByUsername_WhenNotExists_ShouldThrowException() {
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getUser("nobody"));
    }

    @Test
    @DisplayName("updateUser: должен менять логин, пароль (в зашифрованном виде) и роли")
    void updateUser_WhenExists_ShouldUpdateFields() {
        Role userRole = Role.builder().id(1L).title("USER").build();
        UserDto request = new UserDto(2L, "manager2", "newPassword1", Set.of("USER"), null);
        when(userRepository.findById(2L)).thenReturn(Optional.of(manager));
        when(roleRepository.findByTitle("USER")).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("newPassword1")).thenReturn("{hash}newPassword1");
        when(userRepository.save(manager)).thenReturn(manager);

        UserDto result = service.updateUser(2L, request);

        assertEquals("manager2", manager.getUsername());
        assertEquals("{hash}newPassword1", manager.getPassword());
        assertEquals(Set.of(userRole), manager.getRoles());
        assertEquals(Set.of("USER"), result.role());
        verify(userRepository).save(manager);
    }

    @Test
    @DisplayName("updateUser: должен выбрасывать ResourceNotFoundException, если пользователя нет")
    void updateUser_WhenNotExists_ShouldThrowException() {
        UserDto request = new UserDto(99L, "x", "newPassword1", Set.of(), null);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.updateUser(99L, request));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteUser: должен удалять пользователя и возвращать сообщение")
    void deleteUser_WhenExists_ShouldDeleteAndReturnMessage() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(manager));

        String result = service.deleteUser(2L);

        assertEquals("User with 2 deleted successfully", result);
        verify(userRepository).delete(manager);
    }

    @Test
    @DisplayName("deleteUser: должен выбрасывать RuntimeException, если пользователя нет")
    void deleteUser_WhenNotExists_ShouldThrowException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.deleteUser(99L));

        assertEquals("User not found", exception.getMessage());
        verify(userRepository, never()).delete(any(User.class));
    }
}
