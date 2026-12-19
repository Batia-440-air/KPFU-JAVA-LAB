package ru.university.warehouse.service;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.PermissionRequest;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Permission;
import ru.university.warehouse.repository.PermissionRepository;
import ru.university.warehouse.repository.RoleRepository;

@Service
@RequiredArgsConstructor
public class PermissionService {
    private static final Set<String> WAREHOUSE_OPERATIONS = Set.of("read", "write", "delete");
    private final PermissionRepository permissions;
    private final RoleRepository roles;

    public List<Permission> findAll() {
        return permissions.findAll(Sort.by("id"));
    }

    public Permission findById(Long id) {
        return permissions.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Разрешение не найдено"));
    }

    public Permission create(PermissionRequest request) {
        return permissions.save(Permission.builder()
                .permission(request.permission()).operation(request.operation()).build());
    }

    @Transactional
    public Permission update(Long id, PermissionRequest request) {
        Permission permission = findById(id);
        if (isBuiltIn(permission) && !(permission.getPermission().equals(request.permission())
                && permission.getOperation().equals(request.operation()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Код встроенного разрешения изменить нельзя");
        }
        permission.setPermission(request.permission());
        permission.setOperation(request.operation());
        return permission;
    }

    @Transactional
    public void delete(Long id) {
        Permission permission = findById(id);
        if (isBuiltIn(permission)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Встроенное разрешение удалить нельзя");
        }
        if (roles.existsByPermissions_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Разрешение назначено ролям");
        }
        permissions.delete(permission);
    }

    private boolean isBuiltIn(Permission permission) {
        return "clothes".equals(permission.getPermission()) && WAREHOUSE_OPERATIONS.contains(permission.getOperation());
    }
}
