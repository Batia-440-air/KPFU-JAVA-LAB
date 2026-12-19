package ru.university.warehouse.controller;

import java.time.LocalDate;
import java.util.UUID;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.model.StockReportType;
import ru.university.warehouse.report.SavedReportService;
import ru.university.warehouse.report.SavedReportService.Result;
import ru.university.warehouse.report.SavedReportService.Summary;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Отчёты")
@RequiredArgsConstructor
public class SavedReportController {
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private final SavedReportService service;

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Запустить формирование отчёта")
    public Summary start(@RequestParam(defaultValue = "STOCK_LEVELS") StockReportType type,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        return service.request(type, from, to);
    }

    @GetMapping
    @Operation(summary = "История сохранённых отчётов")
    public Page<Summary> list(@RequestParam(required = false) StockReportType type,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
            @ParameterObject @PageableDefault(sort = "requestedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.find(type, from, to, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Открыть отчёт по reportId")
    public Result get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping(value = "/{id}/export", produces = XLSX)
    @Operation(summary = "Скачать сохранённый отчёт в Excel")
    @ApiResponse(responseCode = "200", description = "Файл XLSX",
            content = @Content(mediaType = XLSX, schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<byte[]> export(@PathVariable UUID id, @RequestParam(defaultValue = "xlsx") String format) {
        if (!"xlsx".equalsIgnoreCase(format)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Доступный формат: xlsx");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"warehouse-" + id + ".xlsx\"")
                .body(service.exportResult(service.get(id)));
    }
}
