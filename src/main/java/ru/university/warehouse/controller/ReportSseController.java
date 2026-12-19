package ru.university.warehouse.controller;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import io.swagger.v3.oas.annotations.tags.Tag;

import ru.university.warehouse.dto.ReportCompletedEvent;
import ru.university.warehouse.report.SavedReportService;
import ru.university.warehouse.report.SavedReportWorker;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Отчёты")
public class ReportSseController {
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError((e) -> emitters.remove(emitter));

        return emitter;
    }

    @EventListener
    public void onReportCompleted(ReportCompletedEvent event) {
        send(event.reportId(), "report-ready", event);
    }

    @EventListener
    public void onSavedReportCompleted(SavedReportService.Result event) {
        send(event.reportId().toString(), "report-ready", event);
    }

    @EventListener
    public void onSavedReportFailed(SavedReportWorker.Failed event) {
        send(event.report().reportId().toString(), "report-failed", event.report());
    }

    private void send(String id, String name, Object event) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().id(id).name(name).data(event));
            } catch (Exception e) {
                emitters.remove(emitter);
            }
        }
    }

}
