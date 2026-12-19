package ru.university.warehouse.controller;

import java.security.Principal;
import java.time.LocalDate;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.SaleRequest;
import ru.university.warehouse.dto.SaleResponse;
import ru.university.warehouse.service.SaleService;

@RestController
@RequestMapping("/api/sales")
@Tag(name = "Продажи")
@RequiredArgsConstructor
public class SaleController {
    private final SaleService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оформить продажу и списать товары со склада")
    public SaleResponse create(@Valid @RequestBody SaleRequest request, Principal cashier) {
        return service.create(request, cashier.getName());
    }

    @GetMapping("/{id}")
    public SaleResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping
    public Page<SaleResponse> find(@RequestParam(required = false) Long storeId,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @ParameterObject @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.find(storeId, from, to, pageable);
    }
}
