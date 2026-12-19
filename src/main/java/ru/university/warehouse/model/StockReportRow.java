package ru.university.warehouse.model;

import jakarta.persistence.Embeddable;

@Embeddable
public record StockReportRow(Long productId, String title, int openingStock, long received, long issued,
        long adjustments, int stockQuantity, int minStockQuantity, String stockStatus) {}
