package ru.university.warehouse.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ReportCompletedEvent(String reportId, String status, LocalDateTime generatedAt,
                                   int total, List<ReportProduct> products) {
}
