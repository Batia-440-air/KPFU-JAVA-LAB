package ru.university.warehouse.report;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.SavedStockReport;
import ru.university.warehouse.model.StockMovement;
import ru.university.warehouse.model.StockReportRow;
import ru.university.warehouse.model.StockReportType;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.StockMovementRepository;
import ru.university.warehouse.service.WarehouseDates;

@Component
@RequiredArgsConstructor
public class ReportSnapshot {
    private final ClothesRepository clothes;
    private final StockMovementRepository movements;
    private final WarehouseDates dates;

    public List<StockReportRow> collect(SavedStockReport report) {
        Instant from = dates.start(report.getPeriodFrom());
        Instant until = dates.start(report.getPeriodTo().plusDays(1));
        Map<Long, Balances> totals = new TreeMap<>();
        for (Clothes item : clothes.findAll()) {
            totals.put(item.getId(), new Balances(item.getTitle(), item.getQuantity(),
                    item.getEffectiveMinStockQuantity()));
        }
        for (StockMovement movement : movements.findByOccurredAtGreaterThanEqualOrderByIdAsc(from)) {
            Balances balance = totals.computeIfAbsent(movement.getProductId(),
                    ignored -> new Balances(movement.getTitle(), 0, Clothes.DEFAULT_MIN_STOCK));
            balance.apply(movement, until);
        }

        List<StockReportRow> rows = new ArrayList<>();
        for (var item : totals.entrySet()) {
            Balances balance = item.getValue();
            if (report.getType() == StockReportType.NO_ISSUES && (balance.end == 0 || balance.issued > 0)) {
                continue;
            }
            if (!balance.existedDuringPeriod) {
                continue;
            }
            rows.add(balance.toRow(item.getKey()));
        }
        return rows;
    }

    private static final class Balances {
        private final String title;
        private final int threshold;
        private int start;
        private int end;
        private long received;
        private long issued;
        private long adjustments;
        private boolean seenMovement;
        private boolean existedDuringPeriod = true;

        private Balances(String title, int quantity, int threshold) {
            this.title = title;
            start = quantity;
            end = quantity;
            this.threshold = threshold;
        }

        private void apply(StockMovement entry, Instant until) {
            boolean inPeriod = entry.getOccurredAt().isBefore(until);
            if (!seenMovement) {
                start = entry.getBeforeQuantity();
                end = start;
                existedDuringPeriod = inPeriod || !isCatalogCreation(entry);
                seenMovement = true;
            }
            if (inPeriod) {
                end = entry.getAfterQuantity();
                switch (entry.getType()) {
                    case RECEIPT -> received += entry.getQuantity();
                    case ISSUE -> issued += entry.getQuantity();
                    case ADJUSTMENT -> adjustments += (long) entry.getAfterQuantity() - entry.getBeforeQuantity();
                }
            }
        }

        private boolean isCatalogCreation(StockMovement entry) {
            return entry.getSource().equals("CATALOG_CREATE") || entry.getSource().equals("CSV_IMPORT");
        }

        private StockReportRow toRow(Long id) {
            String status = end == 0 ? "OUT_OF_STOCK" : end <= threshold ? "LOW_STOCK" : "IN_STOCK";
            return new StockReportRow(id, title, start, received, issued, adjustments, end, threshold, status);
        }
    }
}
