package ru.university.warehouse.repository;

import java.util.Optional;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import ru.university.warehouse.dto.ReportProduct;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Clothes;

public interface ClothesRepository extends JpaRepository<Clothes, Long>, JpaSpecificationExecutor<Clothes> {
    boolean existsByCategory_Id(Long categoryId);

    @Query("""
            select new ru.university.warehouse.dto.ReportProduct(
                c.id, c.title, category.name, supplier.name, c.price, c.size, c.quantity, c.status)
            from Clothes c
            left join c.category category
            left join c.supplier supplier
            order by c.id
            """)
    List<ReportProduct> findProductsForReport();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Clothes c where c.id = :id")
    Optional<Clothes> findForUpdate(Long id);

    default Clothes requireForUpdate(Long id) {
        return findForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Товар не найден"));
    }
}
