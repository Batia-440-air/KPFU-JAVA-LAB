package ru.university.warehouse;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.model.Permission;
import ru.university.warehouse.model.Role;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.PermissionRepository;
import ru.university.warehouse.repository.RoleRepository;
import ru.university.warehouse.repository.UserRepository;

@EnableCaching
@SpringBootApplication
@RequiredArgsConstructor
public class WarehouseApplication implements ApplicationRunner {
    private final PermissionRepository permissions;
    private final RoleRepository roles;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public static void main(String[] args) {
        SpringApplication.run(WarehouseApplication.class, args);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Permission read = permission("read");
        Permission write = permission("write");
        Permission delete = permission("delete");
        Role user = role("USER", Set.of(read));
        Role manager = role("MANAGER", Set.of(read, write));
        Role admin = role("ADMIN", Set.of(read, write, delete));
        role("MODERATOR", Set.of());
        for (Role role : List.of(user, manager, admin)) {
            String login = role.getTitle().toLowerCase(Locale.ROOT);
            if (users.findByUsername(login).isEmpty()) {
                users.save(User.builder().username(login).password(encoder.encode(login))
                        .roles(Set.of(role)).build());
            }
        }
    }

    private Permission permission(String operation) {
        return permissions.findByPermissionAndOperation("clothes", operation)
                .orElseGet(() -> permissions.save(Permission.builder()
                        .permission("clothes").operation(operation).build()));
    }

    private Role role(String title, Set<Permission> grants) {
        return roles.findByTitle(title).orElseGet(() -> roles.save(Role.builder()
                .title(title).permissions(new HashSet<>(grants)).build()));
    }
}
