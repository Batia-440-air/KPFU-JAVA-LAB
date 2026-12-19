package ru.university.warehouse.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ru.university.warehouse.dto.StockMovementRequest;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.StockMovement;
import ru.university.warehouse.model.StockMovementType;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.StockMovementRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class StockMovementService {
    private final ClothesRepository clothes;
    private final StockMovementRepository movements;
    private final WarehouseDates dates;

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public List<StockMovement> post(StockMovementRequest request) {
        if (request.type() == StockMovementType.ADJUSTMENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Выберите RECEIPT или ISSUE");
        }
        Map<Long, Long> quantities = new TreeMap<>();
        for (var line : request.items()) {
            quantities.merge(line.productId(), (long) line.quantity(), Long::sum);
        }

        UUID operation = UUID.randomUUID();
        List<StockMovement> result = new ArrayList<>();
        for (var line : quantities.entrySet()) {
            Clothes item = clothes.requireForUpdate(line.getKey());
            long delta = request.type() == StockMovementType.RECEIPT ? line.getValue() : -line.getValue();
            result.add(change(item, delta, request.type(), operation, "MANUAL"));
        }
        return result;
    }

    // Вызывается в одной транзакции с изменением накладной, карточки или продажи.
    public StockMovement change(Clothes item, long delta, StockMovementType type, UUID operation, String source) {
        long remaining = item.getQuantity() + delta;
        if (remaining < 0 || remaining > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Недопустимый остаток товара «" + item.getTitle() + "»: " + remaining);
        }
        int before = item.getQuantity();
        item.setQuantity((int) remaining);
        return record(item, before, (int) remaining, type, operation, source);
    }

    public StockMovement record(Clothes item, int before, int after, StockMovementType type, UUID operation,
            String source) {
        if (before > item.getEffectiveMinStockQuantity() && after <= item.getEffectiveMinStockQuantity()) {
            log.info("Низкий остаток: товар {}, остаток {}, порог {}", item.getId(), after,
                    item.getEffectiveMinStockQuantity());
        }
        return movements.save(new StockMovement(operation, item, type, before, after, Instant.now(), source));
    }

    @Transactional(readOnly = true)
    public Page<StockMovement> find(Long productId, StockMovementType type, LocalDate from, LocalDate to,
            Pageable pageable) {
        dates.validate(from, to);
        Specification<StockMovement> filters = (root, query, cb) -> {
            var filter = cb.conjunction();
            if (productId != null) filter = cb.and(filter, cb.equal(root.get("productId"), productId));
            if (type != null) filter = cb.and(filter, cb.equal(root.get("type"), type));
            if (from != null) filter = cb.and(filter, cb.greaterThanOrEqualTo(root.get("occurredAt"), dates.start(from)));
            if (to != null) filter = cb.and(filter, cb.lessThan(root.get("occurredAt"), dates.start(to.plusDays(1))));
            return filter;
        };
        return movements.findAll(filters, pageable);
    }
}
