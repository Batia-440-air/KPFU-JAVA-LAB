package ru.university.warehouse.report;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.cache.annotation.CacheEvict;
import ru.university.warehouse.exception.InvalidFileException;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.ClothesCategory;
import ru.university.warehouse.model.StockMovementType;
import ru.university.warehouse.service.StockMovementService;
import ru.university.warehouse.repository.ClothesCategoryRepository;
import ru.university.warehouse.repository.ClothesRepository;

@Component
@RequiredArgsConstructor
public class ClothesRowImporter {
    private final ClothesRepository repository;
    private final ClothesCategoryRepository categoryRepository;
    private final StockMovementService stock;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public void importRow(String title, String categoryName, String size, BigDecimal price, int quantity) {
        if (title.isBlank() || categoryName.isBlank() || size.isBlank()) {
            throw new InvalidFileException("Заполните название, категорию и размер");
        }
        if (price.signum() <= 0 || price.scale() > 2 || price.precision() - price.scale() > 12 || quantity < 0) {
            throw new InvalidFileException("Проверьте цену за штуку и количество");
        }
        ClothesCategory category = categoryRepository.findByName(categoryName).orElseGet(
                () -> categoryRepository.save(
                        ClothesCategory.builder().name(categoryName).build()));
        Clothes clothes = Clothes.builder()
                .title(title).category(category)
                .size(size).price(price)
                .build();
        clothes.setQuantity(quantity);
        Clothes saved = repository.save(clothes);
        stock.record(saved, 0, quantity, StockMovementType.ADJUSTMENT, UUID.randomUUID(), "CSV_IMPORT");
    }
}
