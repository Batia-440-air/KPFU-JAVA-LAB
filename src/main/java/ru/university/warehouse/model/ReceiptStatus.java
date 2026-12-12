package ru.university.warehouse.model;

/** Статус приходной накладной. */
public enum ReceiptStatus {
    DRAFT,             // черновик
    PENDING_APPROVAL,  // ждёт подтверждения
    ACCEPTED,          // товар принят на склад
    REJECTED,          // отклонена
    CANCELLED          // отменена
}
