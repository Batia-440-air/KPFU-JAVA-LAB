package ru.university.warehouse.config;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.model.Permission;
import ru.university.warehouse.model.Role;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.PermissionRepository;
import ru.university.warehouse.repository.RoleRepository;
import ru.university.warehouse.repository.UserRepository;

/**
 * Начальные данные: права на работу с одеждой, роли и пользователи
 * (admin/admin, manager/manager, user/user).
 * В тестах (профиль "test") не запускается.
 */
@Component
@RequiredArgsConstructor
@Profile("!test")
public class DataInitializer implements ApplicationRunner {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final PermissionRepository permissionRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Permission read = createPermissionIfNotExists("read");
        Permission write = createPermissionIfNotExists("write");
        Permission delete = createPermissionIfNotExists("delete");

        Role user = createRoleIfNotExists("USER", Set.of(read));
        Role manager = createRoleIfNotExists("MANAGER", Set.of(read, write));
        Role admin = createRoleIfNotExists("ADMIN", Set.of(read, write, delete));
        createRoleIfNotExists("MODERATOR", Set.of());

        createUsersIfNotExists(List.of(user, manager, admin));
    }

    private void createUsersIfNotExists(List<Role> roles) {
        for (Role role : roles) {
            String login = role.getTitle().toLowerCase(Locale.ROOT);
            if (userRepository.findByUsername(login).isEmpty()) {
                userRepository.save(User.builder()
                        .username(login)
                        .password(passwordEncoder.encode(login))
                        .roles(Set.of(role))
                        .build());
            }
        }
    }

    private Role createRoleIfNotExists(String title, Set<Permission> permissions) {
        return roleRepository.findByTitle(title).orElseGet(() -> roleRepository.save(Role.builder()
                .title(title)
                .permissions(new HashSet<>(permissions))
                .build()));
    }

    private Permission createPermissionIfNotExists(String operation) {
        return permissionRepository.findByPermissionAndOperation("clothes", operation)
                .orElseGet(() -> permissionRepository.save(Permission.builder()
                        .permission("clothes")
                        .operation(operation)
                        .build()));
    }
}
