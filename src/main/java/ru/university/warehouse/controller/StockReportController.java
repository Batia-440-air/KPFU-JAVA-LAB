package ru.university.warehouse.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.report.StockReportService;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Tag(name = "Отчёты")
public class StockReportController {
    private final StockReportService service;

    @GetMapping(value = "/export", produces = "text/csv;charset=UTF-8")
    @Operation(summary = "Скачать текущий отчёт по складу в CSV")
    @ApiResponse(responseCode = "200", description = "CSV-файл с остатками",
            content = @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<byte[]> export() {
        String disposition = ContentDisposition.attachment().filename("warehouse-stock.csv").build().toString();
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, disposition).body(service.exportCsv());
    }
}
