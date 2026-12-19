package ru.university.warehouse.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "warehouse_reports")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SavedStockReport {
    public enum Status { PENDING, COMPLETED, FAILED }

    @Id
    private UUID id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockReportType type;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;
    @Column(nullable = false)
    private LocalDate periodFrom;
    @Column(nullable = false)
    private LocalDate periodTo;
    @Column(nullable = false)
    private Instant requestedAt;
    private Instant generatedAt;
    @ElementCollection
    @CollectionTable(name = "warehouse_report_rows", joinColumns = @JoinColumn(name = "report_id"))
    @OrderColumn(name = "row_index")
    private List<StockReportRow> rows = new ArrayList<>();

    public SavedStockReport(StockReportType type, LocalDate from, LocalDate to) {
        this.id = UUID.randomUUID();
        this.type = type;
        periodFrom = from;
        periodTo = to;
        requestedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        status = Status.PENDING;
    }

    public void complete(List<StockReportRow> products) {
        rows.addAll(products);
        generatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        status = Status.COMPLETED;
    }

    public void fail() {
        status = Status.FAILED;
        generatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
