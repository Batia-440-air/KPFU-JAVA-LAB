package ru.university.warehouse.controller;

import java.time.LocalDate;
import java.util.List;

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
import ru.university.warehouse.dto.StockMovementRequest;
import ru.university.warehouse.model.StockMovement;
import ru.university.warehouse.model.StockMovementType;
import ru.university.warehouse.service.StockMovementService;

@RestController
@RequestMapping("/api/stock-movements")
@Tag(name = "Складские движения")
@RequiredArgsConstructor
public class StockMovementController {
    private final StockMovementService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Провести поступление или выдачу")
    public List<StockMovement> post(@Valid @RequestBody StockMovementRequest request) {
        return service.post(request);
    }

    @GetMapping
    @Operation(summary = "История движений по товарам")
    public Page<StockMovement> find(@RequestParam(required = false) Long productId,
            @RequestParam(required = false) StockMovementType type,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @ParameterObject @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.find(productId, type, from, to, pageable);
    }
}
