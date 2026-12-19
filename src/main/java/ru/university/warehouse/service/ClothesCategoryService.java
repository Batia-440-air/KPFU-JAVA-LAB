package ru.university.warehouse.service;

import java.util.List;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.ClothesCategory;
import ru.university.warehouse.repository.ClothesCategoryRepository;
import ru.university.warehouse.repository.ClothesRepository;

@Service
@RequiredArgsConstructor
public class ClothesCategoryService {

    private final ClothesCategoryRepository repository;
    private final ClothesRepository clothesRepository;

    public List<ClothesCategory> findAll() {
        return repository.findAll();
    }

    public ClothesCategory findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Категория не найдена"));
    }

    public ClothesCategory create(ClothesCategory category) {
        return repository.save(category);
    }

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public ClothesCategory update(Long id, String name) {
        ClothesCategory category = findById(id);
        category.setName(name.trim());
        return category;
    }

    @Transactional
    public void delete(Long id) {
        ClothesCategory category = findById(id);
        if (clothesRepository.existsByCategory_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "В категории есть товары. Сначала перенесите их в другую категорию.");
        }
        repository.delete(category);
    }
}
