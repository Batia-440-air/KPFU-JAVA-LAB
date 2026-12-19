package ru.university.warehouse.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.service.StockAnalyticsService;
import ru.university.warehouse.service.StockAnalyticsService.AbcRow;

@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Аналитика")
@RequiredArgsConstructor
public class AnalyticsController {
    private final StockAnalyticsService service;

    @GetMapping("/abc")
    @Operation(summary = "ABC-анализ товаров по выручке")
    public List<AbcRow> abc() {
        return service.abc();
    }
}
