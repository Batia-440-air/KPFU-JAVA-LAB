package ru.university.warehouse.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.university.warehouse.model.GoodsReceipt;

public interface ReceiptRepository extends JpaRepository<GoodsReceipt, Long> {
    @Override
    @EntityGraph(attributePaths = {"supplier", "items", "createdBy"})
    Optional<GoodsReceipt> findById(Long id);
}
