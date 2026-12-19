package ru.university.warehouse.service;

import java.util.List;
import java.util.UUID;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.ClothesRequest;
import ru.university.warehouse.dto.ClothesResponse;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.ClothesCategory;
import ru.university.warehouse.model.ClothesStatus;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.model.StockMovementType;
import ru.university.warehouse.repository.ClothesCategoryRepository;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.SupplierRepository;
import ru.university.warehouse.repository.spec.ClothesSpecifications;
import ru.university.warehouse.storage.StorageService;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ClothesService {
    private final ClothesRepository clothes;
    private final ClothesCategoryRepository categories;
    private final SupplierRepository suppliers;
    private final StorageService storage;
    private final StockMovementService stock;

    public Page<ClothesResponse> search(Long categoryId, ClothesStatus status, String title, Pageable pageable) {
        return clothes.findAll(ClothesSpecifications.withFilter(categoryId, status, title), pageable)
                .map(this::toResponse);
    }

    public Page<ClothesResponse> search(Long categoryId, ClothesStatus status, String title, Long supplierId,
            Boolean lowStock, Integer stockQuantity, Pageable pageable) {
        if (supplierId == null && lowStock == null && stockQuantity == null) {
            return search(categoryId, status, title, pageable);
        }
        var filters = ClothesSpecifications.withFilter(categoryId, status, title)
                .and(ClothesSpecifications.stockFilter(supplierId, lowStock, stockQuantity));
        return clothes.findAll(filters, pageable).map(this::toResponse);
    }

    @Cacheable(cacheNames = "clothesCatalog", key = "'available'")
    public List<ClothesResponse> findAllAvailable() {
        return clothes.findAll(ClothesSpecifications.withFilter(null, ClothesStatus.IN_STOCK, null))
                .stream().map(this::toResponse).toList();
    }

    public ClothesResponse findById(Long id) {
        return toResponse(clothes.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар не найден")));
    }

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public ClothesResponse create(ClothesRequest request) {
        Clothes item = new Clothes();
        setFields(item, request);
        Clothes saved = clothes.save(item);
        stock.record(saved, 0, saved.getQuantity(), StockMovementType.ADJUSTMENT, UUID.randomUUID(), "CATALOG_CREATE");
        return toResponse(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public ClothesResponse update(ClothesRequest request, Long id) {
        Clothes item = clothes.requireForUpdate(id);
        int before = item.getQuantity();
        setFields(item, request);
        if (before != item.getQuantity()) {
            stock.record(item, before, item.getQuantity(), StockMovementType.ADJUSTMENT,
                    UUID.randomUUID(), "CATALOG_UPDATE");
        }
        return toResponse(item);
    }

    private void setFields(Clothes item, ClothesRequest request) {
        item.setTitle(request.title().trim());
        item.setSize(request.size().trim());
        item.setPrice(request.price());
        item.setQuantity(request.quantity());
        if (request.minStockQuantity() != null) {
            item.setMinStockQuantity(request.minStockQuantity());
        }
        item.setCategory(request.categoryId() == null ? null : categories.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена")));
        item.setSupplier(resolveSupplier(request.supplier()));
    }

    private Supplier resolveSupplier(Supplier input) {
        if (input == null) return null;
        if (input.getId() != null) {
            return suppliers.findById(input.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Поставщик не найден"));
        }
        if (input.getName() == null || input.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Укажите название поставщика");
        }
        input.setName(input.getName().trim());
        return suppliers.findFirstByNameAndPhoneOrderById(input.getName(), input.getPhone())
                .orElseGet(() -> suppliers.save(input));
    }

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public void delete(Long id) {
        Clothes item = clothes.requireForUpdate(id);
        stock.record(item, item.getQuantity(), 0, StockMovementType.ADJUSTMENT,
                UUID.randomUUID(), "CATALOG_DELETE");
        clothes.delete(item);
    }

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public String uploadPhoto(Long id, MultipartFile file) {
        Clothes item = clothes.requireForUpdate(id);
        String url = storage.store("clothes-photos", file);
        item.setPhotoUrl(url);
        return url;
    }

    private ClothesResponse toResponse(Clothes item) {
        ClothesCategory category = item.getCategory();
        return new ClothesResponse(item.getId(), item.getTitle(), item.getSize(), item.getQuantity(),
                item.getPrice(), item.getSupplier(), item.getStatus(),
                category == null ? null : category.getId(), category == null ? null : category.getName(),
                item.getPhotoUrl(), item.getEffectiveMinStockQuantity());
    }
}
