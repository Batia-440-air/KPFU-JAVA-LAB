package ru.university.warehouse.subscriber;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ru.university.warehouse.dto.ReportCompletedEvent;
import ru.university.warehouse.dto.ReportProduct;
import ru.university.warehouse.dto.ReportRequestedEvent;
import ru.university.warehouse.repository.ClothesRepository;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReportEventSubscriber {
    private final ApplicationEventPublisher eventPublisher;
    private final ClothesRepository clothes;

    @Async("taskExecutor")
    @EventListener
    public void handleReportRequested(ReportRequestedEvent event) {
        log.info("[Поток : {}] Начата генерация отчета {} от {}",
                Thread.currentThread().getName(),
                event.reportId(),
                event.requestedAt());

        List<ReportProduct> products = clothes.findProductsForReport();
        ReportCompletedEvent report = new ReportCompletedEvent(event.reportId(), "COMPLETED",
                LocalDateTime.now(), products.size(), products);
        log.info("[Поток : {}] Выполнена генерация отчета {}",
                Thread.currentThread().getName(),
                event.reportId());
        eventPublisher.publishEvent(report);
    }
}
