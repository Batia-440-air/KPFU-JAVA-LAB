package ru.university.warehouse.scheduler;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.model.StockReportType;
import ru.university.warehouse.report.SavedReportService;
import ru.university.warehouse.service.WarehouseDates;

@Component
@RequiredArgsConstructor
public class SavedReportScheduler {
    private final SavedReportService reports;
    private final WarehouseDates dates;

    @Scheduled(cron = "${app.warehouse.stock-levels-cron:0 0 20 * * MON-FRI}",
            zone = "${app.warehouse.zone:Europe/Moscow}")
    public void closingStock() {
        var today = dates.today();
        reports.request(StockReportType.STOCK_LEVELS, today, today);
    }

    @Scheduled(cron = "${app.warehouse.movements-cron:0 5 0 * * MON}",
            zone = "${app.warehouse.zone:Europe/Moscow}")
    public void weeklyMovements() {
        var monday = dates.today();
        reports.request(StockReportType.STOCK_MOVEMENT, monday.minusDays(7), monday.minusDays(1));
    }

    @Scheduled(cron = "${app.warehouse.no-issues-cron:0 10 0 1 * *}",
            zone = "${app.warehouse.zone:Europe/Moscow}")
    public void monthlyNoIssues() {
        var today = dates.today();
        reports.request(StockReportType.NO_ISSUES, today.minusDays(30), today.minusDays(1));
    }
}
