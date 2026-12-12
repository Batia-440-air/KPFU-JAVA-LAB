package ru.university.warehouse.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

import ru.university.warehouse.model.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    Optional<Supplier> findFirstByNameAndPhoneOrderById(String name, String phone);

}
