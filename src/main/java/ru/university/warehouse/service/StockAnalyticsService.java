package ru.university.warehouse.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.StockForecast;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.StockMovementType;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.SaleRepository;
import ru.university.warehouse.repository.StockMovementRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockAnalyticsService {
    private final ClothesRepository clothes;
    private final StockMovementRepository movements;
    private final SaleRepository sales;
    private final WarehouseDates dates;

    public StockForecast forecast(Long id, int days) {
        var product = clothes.findById(id).orElseThrow(() -> new ResourceNotFoundException("Товар не найден"));
        LocalDate today = dates.today();
        long issued = movements.quantityByProduct(id, StockMovementType.ISSUE,
                dates.start(today.minusDays(days - 1L)), Instant.now());
        int quantity = product.getQuantity();
        BigDecimal rate = BigDecimal.valueOf(issued).divide(BigDecimal.valueOf(days), 4, RoundingMode.HALF_UP);
        LocalDate forecast = null;
        if (quantity == 0) {
            forecast = today;
        } else if (issued > 0) {
            long daysToEmpty = BigDecimal.valueOf((long) quantity * days).divide(BigDecimal.valueOf(issued),
                    0, RoundingMode.CEILING).longValueExact();
            forecast = today.plusDays(daysToEmpty);
        }
        return new StockForecast(id, quantity, days, issued, rate, forecast);
    }

    public List<AbcRow> abc() {
        var sold = sales.revenueByProduct();
        BigDecimal total = sold.stream().map(SaleRepository.Revenue::getRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal a = total.multiply(new BigDecimal("0.80"));
        BigDecimal b = total.multiply(new BigDecimal("0.95"));
        BigDecimal cumulative = BigDecimal.ZERO;
        List<AbcRow> result = new ArrayList<>();
        for (var row : sold) {
            String group = cumulative.compareTo(a) < 0 ? "A" : cumulative.compareTo(b) < 0 ? "B" : "C";
            result.add(new AbcRow(row.getProductId(), row.getTitle(), row.getQuantity(), row.getRevenue(), group));
            cumulative = cumulative.add(row.getRevenue());
        }
        return result;
    }

    public record AbcRow(Long productId, String title, long soldQuantity, BigDecimal revenue, String abcClass) {}
}
