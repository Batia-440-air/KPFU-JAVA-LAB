package ru.university.warehouse.model;

/** Статус товара на складе. */
public enum ClothesStatus {
    IN_STOCK,      // есть на складе
    OUT_OF_STOCK,  // закончился
    SHIPPED,       // отгружен в магазин
    WRITTEN_OFF    // списан (брак)
}
