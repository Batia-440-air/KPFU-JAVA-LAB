package ru.university.warehouse.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.university.warehouse.model.ClothesCategory;

public interface ClothesCategoryRepository extends
        JpaRepository<ClothesCategory, Long> {
    Optional<ClothesCategory> findByName(String name);
}
