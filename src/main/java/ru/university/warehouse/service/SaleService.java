package ru.university.warehouse.service;

import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.SaleRequest;
import ru.university.warehouse.dto.SaleResponse;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Sale;
import ru.university.warehouse.model.StockMovementType;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.SaleRepository;

@Service
@RequiredArgsConstructor
public class SaleService {
    private final SaleRepository sales;
    private final ClothesRepository clothes;
    private final StoreService stores;
    private final StockMovementService stock;
    private final WarehouseDates dates;

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public SaleResponse create(SaleRequest request, String cashier) {
        Sale sale = new Sale(stores.get(request.storeId()), cashier, UUID.randomUUID());
        Map<Long, Long> quantities = new TreeMap<>();
        for (var line : request.items()) {
            quantities.merge(line.productId(), (long) line.quantity(), Long::sum);
        }
        for (var line : quantities.entrySet()) {
            var product = clothes.requireForUpdate(line.getKey());
            stock.change(product, -line.getValue(), StockMovementType.ISSUE, sale.getOperationId(), "SALE");
            sale.add(product, line.getValue().intValue());
        }
        return SaleResponse.from(sales.save(sale));
    }

    @Transactional(readOnly = true)
    public SaleResponse get(Long id) {
        return SaleResponse.from(sales.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Продажа не найдена")));
    }

    @Transactional(readOnly = true)
    public Page<SaleResponse> find(Long storeId, LocalDate from, LocalDate to, Pageable pageable) {
        dates.validate(from, to);
        Specification<Sale> filter = (root, query, cb) -> {
            var predicates = cb.conjunction();
            if (storeId != null) predicates = cb.and(predicates, cb.equal(root.get("store").get("id"), storeId));
            if (from != null) predicates = cb.and(predicates, cb.greaterThanOrEqualTo(root.get("soldAt"), dates.start(from)));
            if (to != null) predicates = cb.and(predicates, cb.lessThan(root.get("soldAt"), dates.start(to.plusDays(1))));
            return predicates;
        };
        return sales.findAll(filter, pageable).map(SaleResponse::from);
    }
}
