package ru.university.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.university.warehouse.model.ReceiptItem;

public interface ReceiptItemRepository extends JpaRepository<ReceiptItem, Long> {

}
