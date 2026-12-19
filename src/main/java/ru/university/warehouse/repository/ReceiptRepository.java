package ru.university.warehouse.repository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import ru.university.warehouse.model.GoodsReceipt;

public interface ReceiptRepository extends JpaRepository<GoodsReceipt, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select receipt from GoodsReceipt receipt where receipt.id = :id")
    Optional<GoodsReceipt> findForUpdate(Long id);

    @Override
    @EntityGraph(attributePaths = {"supplier", "items", "createdBy"})
    Optional<GoodsReceipt> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"supplier", "items", "createdBy"})
    List<GoodsReceipt> findAll(Sort sort);
}
