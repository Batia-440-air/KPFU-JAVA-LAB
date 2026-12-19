package ru.university.warehouse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.PermissionRequest;
import ru.university.warehouse.model.Permission;
import ru.university.warehouse.service.PermissionService;

@RestController
@RequestMapping("/api/permissions")
@RequiredArgsConstructor
@Tag(name = "Разрешения")
public class PermissionController {
    private final PermissionService service;

    @GetMapping
    public List<Permission> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Permission get(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Permission create(@Valid @RequestBody PermissionRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public Permission update(@PathVariable("id") Long id, @Valid @RequestBody PermissionRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }
}
