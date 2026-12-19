package ru.university.warehouse.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.UserDto;
import ru.university.warehouse.dto.UserCreateRequest;
import ru.university.warehouse.dto.UserLoggedDto;
import ru.university.warehouse.dto.UserResponse;
import ru.university.warehouse.dto.UserUpdateRequest;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.mapper.UserMapper;
import ru.university.warehouse.model.Role;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.RoleRepository;
import ru.university.warehouse.repository.TokenRepository;
import ru.university.warehouse.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenRepository tokenRepository;

    @Transactional(readOnly = true)
    public List<UserResponse> getUserSummaries() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserSummary(Long id) {
        return toResponse(findUser(id));
    }

    @Transactional
    public UserResponse createManagedUser(UserCreateRequest request) {
        String username = request.username().trim();
        if (userRepository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Логин уже занят");
        }
        User user = User.builder().username(username)
                .password(passwordEncoder.encode(request.password()))
                .roles(findRoles(request.role()))
                .build();
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse editUser(Long id, UserUpdateRequest request, Long adminId) {
        User user = userRepository.findAccountForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        String username = request.username().trim();
        if (userRepository.existsByUsernameAndIdNot(username, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Логин уже занят");
        }
        Set<Role> roles = request.role() == null ? user.getRoles() : findRoles(request.role());
        if (id.equals(adminId) && roles.stream().noneMatch(role -> "ADMIN".equals(role.getTitle()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Нельзя снять роль ADMIN со своей записи");
        }
        if (id.equals(adminId) && Boolean.FALSE.equals(request.enabled())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Нельзя отключить свою запись");
        }
        boolean usernameChanged = !user.getUsername().equals(username);
        if (request.password() != null) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        user.setUsername(username);
        if (request.role() != null) {
            user.setRoles(roles);
        }
        if (request.enabled() != null) {
            user.setEnabled(request.enabled());
        }
        if (usernameChanged || request.password() != null || Boolean.FALSE.equals(request.enabled())) {
            user.setSessionKey(null);
            tokenRepository.deleteByUser(user);
        }
        return toResponse(user);
    }

    @Transactional
    public void removeUser(Long id, Long adminId) {
        if (id.equals(adminId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Нельзя удалить свою запись");
        }
        User user = userRepository.findAccountForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        tokenRepository.deleteByUser(user);
        userRepository.delete(user);
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
    }

    private UserResponse toResponse(User user) {
        UserLoggedDto info = UserMapper.userToUserLoggedDto(user);
        return new UserResponse(user.getId(), info.username(), user.isEnabled(), info.role(), info.permissions());
    }

    public List<UserDto> getUsers() {
        return userRepository.findAll().stream()
                .map(UserMapper::userToUserDto).toList();
    }

    public UserDto create(UserDto userDto) {
        User user = UserMapper.userDtoToUser(userDto);

        user.setRoles(findRoles(userDto.role()));
        user.setPassword(passwordEncoder.encode(userDto.password()));

        return UserMapper.userToUserDto(userRepository.save(user));
    }

    public UserDto getUser(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(
                () -> new ResourceNotFoundException("User not found"));
        return UserMapper.userToUserDto(user);
    }

    public UserDto getUser(String username) {
        User user = userRepository.findByUsername(username).orElseThrow(
                () -> new ResourceNotFoundException("User not found"));
        return UserMapper.userToUserDto(user);
    }

    @Transactional
    public UserDto updateUser(Long userId, UserDto userDto) {
        User user = userRepository.findById(userId).orElseThrow(
                () -> new ResourceNotFoundException("User not found"));

        Set<Role> roles = findRoles(userDto.role());
        user.setUsername(userDto.username());
        user.setPassword(passwordEncoder.encode(userDto.password()));
        user.setRoles(roles);
        user.setSessionKey(null);
        tokenRepository.deleteByUser(user);

        return UserMapper.userToUserDto(userRepository.save(user));
    }

    private Set<Role> findRoles(Set<String> titles) {
        Set<Role> roles = new HashSet<>();
        if (titles != null) {
            for (String title : titles) {
                roles.add(roleRepository.findByTitle(title)
                        .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + title)));
            }
        }
        return roles;
    }

    public String deleteUser(Long userId) {
        // get user from db
        User user = userRepository.findById(userId).orElseThrow(
                () -> new RuntimeException("User not found"));

        userRepository.delete(user);

        return String.format("User with %d deleted successfully", userId);
    }

}
