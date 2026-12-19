package ru.university.warehouse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.ReceiptRequest;
import ru.university.warehouse.model.GoodsReceipt;
import ru.university.warehouse.model.User;
import ru.university.warehouse.service.ReceiptService;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
@Tag(name = "Приходные накладные")
public class ReceiptController {
    private final ReceiptService service;

    @PostMapping
    public GoodsReceipt create(@RequestBody @Valid ReceiptRequest request, @AuthenticationPrincipal User employee) {
        return service.create(request, employee);
    }

    @GetMapping
    public List<GoodsReceipt> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public GoodsReceipt getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public GoodsReceipt update(@PathVariable("id") Long id, @RequestBody @Valid ReceiptRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }
}
