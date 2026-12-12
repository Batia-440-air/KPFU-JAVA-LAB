package ru.university.warehouse.service;

import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.model.ClothesCategory;
import ru.university.warehouse.repository.ClothesCategoryRepository;

@Service
@RequiredArgsConstructor
public class ClothesCategoryService {

    private final ClothesCategoryRepository repository;

    public List<ClothesCategory> findAll() {
        return repository.findAll();
    }

    public ClothesCategory create(ClothesCategory category) {
        return repository.save(category);
    }
}
