package ru.university.warehouse.controller;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import ru.university.warehouse.dto.ReportCompletedEvent;
import ru.university.warehouse.dto.ReportProduct;
import ru.university.warehouse.model.ClothesStatus;

class ReportSseControllerTest {

    private ReportSseController controller;

    private ReportCompletedEvent event;

    @BeforeEach
    void setUp() {
        controller = new ReportSseController();
        ReportProduct product = new ReportProduct(4L, "Футболка детская", "Футболки", "ООО Малыш-Текстиль",
                new BigDecimal("590.00"), "104", 17, ClothesStatus.IN_STOCK);
        event = new ReportCompletedEvent("report-1", "COMPLETED", LocalDateTime.of(2026, 12, 5, 10, 0), 1,
                List.of(product));
    }

    @SuppressWarnings("unchecked")
    private List<SseEmitter> emitters() {
        return (List<SseEmitter>) ReflectionTestUtils.getField(controller, "emitters");
    }

    @Test
    @DisplayName("subscribe: должен создавать бессрочный SseEmitter и запоминать подписчика")
    void subscribe_ShouldCreateEmitterWithoutTimeoutAndRegisterIt() {
        SseEmitter emitter = controller.subscribe();

        assertEquals(0L, emitter.getTimeout());
        assertEquals(1, emitters().size());
        assertTrue(emitters().contains(emitter));
    }

    @Test
    @DisplayName("onReportCompleted: без подписчиков не должен падать")
    void onReportCompleted_WhenNoSubscribers_ShouldDoNothing() {
        assertDoesNotThrow(() -> controller.onReportCompleted(event));
    }

    @Test
    @DisplayName("GET /api/reports/stream: подписчик получает событие report-ready с данными отчёта")
    void stream_ShouldDeliverReportReadyEventToSubscriber() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        MvcResult result = mockMvc.perform(get("/api/reports/stream").accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();

        controller.onReportCompleted(event);

        String body = result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(body.contains("id:report-1"), body);
        assertTrue(body.contains("event:report-ready"), body);
        assertTrue(body.contains("\"status\":\"COMPLETED\""), body);
        assertTrue(body.contains("\"total\":1"), body);
        assertTrue(body.contains("Футболка детская"), body);
    }

    @Test
    @DisplayName("onReportCompleted: отключившийся подписчик (ошибка отправки) удаляется из списка")
    void onReportCompleted_WhenSendFails_ShouldRemoveEmitter() throws IOException {
        SseEmitter broken = mock(SseEmitter.class);
        doThrow(new IOException("клиент закрыл вкладку")).when(broken).send(any(SseEmitter.SseEventBuilder.class));
        emitters().add(broken);
        SseEmitter alive = controller.subscribe();

        controller.onReportCompleted(event);

        assertEquals(List.of(alive), emitters());
    }
}
