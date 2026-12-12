package ru.university.warehouse.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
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

    @PostMapping()
    public ClothesCategory create(@Valid @RequestBody ClothesCategory request) {
        return service.create(request);
    }

}
