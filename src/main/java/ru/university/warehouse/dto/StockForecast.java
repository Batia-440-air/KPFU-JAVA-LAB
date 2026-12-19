package ru.university.warehouse.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StockForecast(Long productId, int stockQuantity, int days, long issuedQuantity,
        BigDecimal dailyIssueRate, LocalDate estimatedOutOfStockDate) {}
