package ru.university.warehouse.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import ru.university.warehouse.model.Sale;

public interface SaleRepository extends JpaRepository<Sale, Long>, JpaSpecificationExecutor<Sale> {
    @Query("""
            select i.productId as productId, max(i.title) as title,
                   sum(i.quantity) as quantity, sum(i.lineTotal) as revenue
            from Sale s join s.items i
            group by i.productId
            order by sum(i.lineTotal) desc, i.productId
            """)
    List<Revenue> revenueByProduct();

    interface Revenue {
        Long getProductId();
        String getTitle();
        long getQuantity();
        BigDecimal getRevenue();
    }
}
