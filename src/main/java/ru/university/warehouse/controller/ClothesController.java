package ru.university.warehouse.controller;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.api.ClothesApi;
import ru.university.warehouse.dto.CsvImportResult;
import ru.university.warehouse.dto.ClothesRequest;
import ru.university.warehouse.dto.ClothesResponse;
import ru.university.warehouse.dto.StockForecast;
import ru.university.warehouse.model.ClothesStatus;
import ru.university.warehouse.report.ClothesImportService;
import ru.university.warehouse.service.ClothesService;
import ru.university.warehouse.service.StockAnalyticsService;

@RequiredArgsConstructor
@RestController
public class ClothesController implements ClothesApi {
    private final ClothesService service;
    private final ClothesImportService importService;
    private final StockAnalyticsService analytics;

    public Page<ClothesResponse> getAll(Long categoryId,
            ClothesStatus status,
            String title, Long supplierId, Boolean lowStock, Integer stockQuantity, Pageable pageable) {
        if (supplierId == null && lowStock == null && stockQuantity == null) {
            return service.search(categoryId, status, title, pageable);
        }
        return service.search(categoryId, status, title, supplierId, lowStock, stockQuantity, pageable);
    }

    public StockForecast forecast(Long id, int days) {
        return analytics.forecast(id, days);
    }

    public ClothesResponse get(Long id) {
        return service.findById(id);
    }

    public List<ClothesResponse> getAllAvailable() {
        return service.findAllAvailable();
    }

    public ClothesResponse create(ClothesRequest request) {
        return service.create(request);
    }

    public ClothesResponse update(ClothesRequest request, Long id) {
        return service.update(request, id);
    }

    public String uploadPhoto(Long id, MultipartFile file) {
        return service.uploadPhoto(id, file);
    }

    public CsvImportResult importCsv(MultipartFile file) {
        try {
            return importService.importCsv(file.getInputStream());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public ResponseEntity<Void> delete(Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

}
