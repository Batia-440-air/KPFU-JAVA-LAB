package ru.university.warehouse.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import ru.university.warehouse.model.StockMovement;
import ru.university.warehouse.model.StockMovementType;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long>,
        JpaSpecificationExecutor<StockMovement> {
    List<StockMovement> findByOccurredAtGreaterThanEqualOrderByIdAsc(Instant from);

    @Query("""
            select coalesce(sum(m.quantity), 0) from StockMovement m
            where m.productId = :productId and m.type = :type and m.occurredAt >= :from and m.occurredAt < :until
            """)
    long quantityByProduct(Long productId, StockMovementType type, Instant from, Instant until);
}
