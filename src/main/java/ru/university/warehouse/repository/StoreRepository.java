package ru.university.warehouse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.university.warehouse.model.Store;

public interface StoreRepository extends JpaRepository<Store, Long> {}
