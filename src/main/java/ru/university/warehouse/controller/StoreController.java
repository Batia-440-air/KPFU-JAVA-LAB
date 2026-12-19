package ru.university.warehouse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.model.Store;
import ru.university.warehouse.service.StoreService;

@RestController
@RequestMapping("/api/stores")
@Tag(name = "Магазины")
@RequiredArgsConstructor
public class StoreController {
    private final StoreService service;

    @GetMapping
    public List<Store> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Store get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Store create(@Valid @RequestBody StoreRequest request) {
        return service.create(request.address());
    }

    @PutMapping("/{id}")
    public Store update(@PathVariable Long id, @Valid @RequestBody StoreRequest request) {
        return service.update(id, request.address());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    public record StoreRequest(@NotBlank @Size(max = 255) String address) {}
}
