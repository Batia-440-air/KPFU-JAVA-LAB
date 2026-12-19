package ru.university.warehouse.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import ru.university.warehouse.model.Sale;
import ru.university.warehouse.model.SaleLine;

public record SaleResponse(Long id, Long storeId, String cashier, UUID operationId, Instant soldAt,
        BigDecimal totalAmount, List<SaleLine> items) {
    public static SaleResponse from(Sale sale) {
        return new SaleResponse(sale.getId(), sale.getStore().getId(), sale.getCashier(), sale.getOperationId(),
                sale.getSoldAt(), sale.getTotalAmount(), List.copyOf(sale.getItems()));
    }
}
