package ru.university.warehouse.report;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.SavedStockReport;
import ru.university.warehouse.model.SavedStockReport.Status;
import ru.university.warehouse.model.StockReportRow;
import ru.university.warehouse.model.StockReportType;
import ru.university.warehouse.repository.SavedStockReportRepository;
import ru.university.warehouse.service.WarehouseDates;

@Service
@RequiredArgsConstructor
public class SavedReportService {
    private final SavedStockReportRepository reports;
    private final WarehouseDates dates;
    private final ReportSnapshot snapshot;
    private final ApplicationEventPublisher events;

    @Transactional
    public Summary request(StockReportType type, LocalDate from, LocalDate to) {
        LocalDate today = dates.today();
        LocalDate end = to == null ? today : to;
        LocalDate start = from == null ? end.minusDays(defaultLookback(type)) : from;
        dates.validate(start, end);
        if (end.isAfter(today)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Дата окончания отчёта находится в будущем");
        }
        SavedStockReport report = reports.save(new SavedStockReport(type, start, end));
        events.publishEvent(new Requested(report.getId()));
        return Summary.from(report);
    }

    private int defaultLookback(StockReportType type) {
        return switch (type) {
            case STOCK_LEVELS -> 0;
            case STOCK_MOVEMENT -> 6;
            case NO_ISSUES -> 29;
        };
    }

    @Transactional(readOnly = true)
    public Page<Summary> find(StockReportType type, LocalDate from, LocalDate to, Pageable pageable) {
        dates.validate(from, to);
        Specification<SavedStockReport> filter = (root, query, cb) -> {
            var predicates = cb.conjunction();
            if (type != null) predicates = cb.and(predicates, cb.equal(root.get("type"), type));
            if (from != null) predicates = cb.and(predicates, cb.greaterThanOrEqualTo(root.get("periodTo"), from));
            if (to != null) predicates = cb.and(predicates, cb.lessThanOrEqualTo(root.get("periodFrom"), to));
            return predicates;
        };
        return reports.findAll(filter, pageable).map(Summary::from);
    }

    @Transactional(readOnly = true)
    public Result get(UUID id) {
        return Result.from(require(id));
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Result generate(UUID id) {
        SavedStockReport report = require(id);
        if (report.getStatus() == Status.PENDING) {
            report.complete(snapshot.collect(report));
        }
        return Result.from(report);
    }

    @Transactional
    public Summary fail(UUID id) {
        SavedStockReport report = require(id);
        if (report.getStatus() == Status.PENDING) {
            report.fail();
        }
        return Summary.from(report);
    }

    public byte[] exportResult(Result result) {
        if (result.status() != Status.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Отчёт ещё недоступен для выгрузки");
        }
        return ReportWorkbook.write(result);
    }

    private SavedStockReport require(UUID id) {
        return reports.findById(id).orElseThrow(() -> new ResourceNotFoundException("Отчёт не найден"));
    }

    public record Requested(UUID id) {}

    public record Summary(UUID reportId, StockReportType type, Status status, LocalDate periodFrom,
            LocalDate periodTo, Instant requestedAt, Instant generatedAt) {
        static Summary from(SavedStockReport report) {
            return new Summary(report.getId(), report.getType(), report.getStatus(), report.getPeriodFrom(),
                    report.getPeriodTo(), report.getRequestedAt(), report.getGeneratedAt());
        }
    }

    public record Result(UUID reportId, StockReportType type, Status status, LocalDate periodFrom,
            LocalDate periodTo, Instant generatedAt, int total, List<StockReportRow> products) {
        static Result from(SavedStockReport report) {
            List<StockReportRow> products = List.copyOf(report.getRows());
            return new Result(report.getId(), report.getType(), report.getStatus(), report.getPeriodFrom(),
                    report.getPeriodTo(), report.getGeneratedAt(), products.size(), products);
        }
    }
}
