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
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.CategoryUpdateRequest;
import ru.university.warehouse.model.ClothesCategory;
import ru.university.warehouse.service.ClothesCategoryService;
import jakarta.validation.Valid;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/clothes_category")
@Tag(name = "Категории одежды")
public class ClothesCategoryController {
    private final ClothesCategoryService service;

    @GetMapping()
    public List<ClothesCategory> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ClothesCategory get(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping()
    public ClothesCategory create(@Valid @RequestBody ClothesCategory request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ClothesCategory update(@PathVariable("id") Long id, @Valid @RequestBody CategoryUpdateRequest request) {
        return service.update(id, request.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }

}
