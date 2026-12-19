package ru.university.warehouse.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.RoleRequest;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Permission;
import ru.university.warehouse.model.Role;
import ru.university.warehouse.repository.PermissionRepository;
import ru.university.warehouse.repository.RoleRepository;
import ru.university.warehouse.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class RoleService {
    private static final Set<String> BUILT_IN = Set.of("ADMIN", "MANAGER", "USER", "MODERATOR");
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final UserRepository users;

    public List<Role> findAll() {
        return roles.findAll(Sort.by("id"));
    }

    public Role findById(Long id) {
        return roles.findById(id).orElseThrow(() -> new ResourceNotFoundException("Роль не найдена"));
    }

    @Transactional
    public Role create(RoleRequest request) {
        Role role = new Role();
        apply(role, request);
        return roles.save(role);
    }

    @Transactional
    public Role update(Long id, RoleRequest request) {
        Role role = findById(id);
        if (BUILT_IN.contains(role.getTitle()) && !role.getTitle().equals(request.title())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Имя встроенной роли изменить нельзя");
        }
        apply(role, request);
        return role;
    }

    private void apply(Role role, RoleRequest request) {
        List<Permission> selected = permissions.findAllById(request.permissionIds());
        if (selected.size() != request.permissionIds().size()) {
            throw new ResourceNotFoundException("Одно из разрешений не найдено");
        }
        role.setTitle(request.title());
        role.setPermissions(new HashSet<>(selected));
    }

    @Transactional
    public void delete(Long id) {
        Role role = findById(id);
        if (BUILT_IN.contains(role.getTitle())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Встроенную роль удалить нельзя");
        }
        if (users.existsByRoles_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Роль назначена пользователям");
        }
        roles.delete(role);
    }
}
