package ru.university.warehouse.api;

import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import ru.university.warehouse.dto.CsvImportResult;
import ru.university.warehouse.dto.ClothesRequest;
import ru.university.warehouse.dto.ClothesResponse;
import ru.university.warehouse.dto.StockForecast;
import ru.university.warehouse.model.ClothesStatus;

@RequestMapping("/api/clothes")
@Tag(name = "Складской каталог")
public interface ClothesApi {
        @GetMapping()
        public Page<ClothesResponse> getAll(@RequestParam(required = false) Long categoryId,
                        @RequestParam(required = false) ClothesStatus status,
                        @RequestParam(required = false) String title,
                        @RequestParam(required = false) Long supplierId,
                        @RequestParam(required = false) Boolean lowStock,
                        @RequestParam(required = false) @Min(0) Integer stockQuantity,
                        @ParameterObject @PageableDefault(page = 0, size = 10, sort = "title") Pageable pageable);

        @GetMapping("/{id}/stock-forecast")
        public StockForecast forecast(@PathVariable Long id,
                        @RequestParam(defaultValue = "30") @Min(1) @Max(365) int days);

        @GetMapping("/available")
        public List<ClothesResponse> getAllAvailable();

        @GetMapping("/{id}")
        public ClothesResponse get(
                        @PathVariable Long id);

        @PostMapping
        public ClothesResponse create(
                        @RequestBody @Valid ClothesRequest entity);

        @PutMapping
        public ClothesResponse update(
                        @RequestBody @Valid ClothesRequest entity, @RequestParam Long id);

        @PostMapping(value = "/{id}/photo", consumes = "multipart/form-data")
        public String uploadPhoto(@PathVariable Long id, @RequestPart("file") MultipartFile file);

        @PostMapping(value = "/import", consumes = "multipart/form-data")
        public CsvImportResult importCsv(@RequestPart("file") MultipartFile file);

        @DeleteMapping
        public ResponseEntity<Void> delete(@RequestParam Long id);
}
