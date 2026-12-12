package ru.university.warehouse.dto;

import java.time.LocalDateTime;

public record ReportRequestedEvent(String reportId, LocalDateTime requestedAt) {

}
