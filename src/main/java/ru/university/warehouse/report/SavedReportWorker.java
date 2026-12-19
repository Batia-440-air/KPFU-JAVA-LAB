package ru.university.warehouse.report;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class SavedReportWorker {
    private final SavedReportService reports;
    private final ApplicationEventPublisher events;

    @Async("taskExecutor")
    @TransactionalEventListener
    public void generate(SavedReportService.Requested event) {
        try {
            var report = reports.generate(event.id());
            log.info("Складской отчёт {} ({}) готов, позиций: {}", report.reportId(), report.type(), report.total());
            events.publishEvent(report);
        } catch (Exception ex) {
            log.error("Ошибка формирования складского отчёта {}", event.id(), ex);
            events.publishEvent(new Failed(reports.fail(event.id())));
        }
    }

    public record Failed(SavedReportService.Summary report) {}
}
