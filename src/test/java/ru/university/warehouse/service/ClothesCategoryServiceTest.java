package ru.university.warehouse.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.university.warehouse.model.ClothesCategory;
import ru.university.warehouse.repository.ClothesCategoryRepository;

@ExtendWith(MockitoExtension.class)
class ClothesCategoryServiceTest {

    @Mock
    private ClothesCategoryRepository repository;

    @InjectMocks
    private ClothesCategoryService service;

    @Test
    @DisplayName("findAll: должен возвращать все категории из репозитория")
    void findAll_ShouldReturnAllCategories() {
        List<ClothesCategory> categories = List.of(
                new ClothesCategory(1L, "Футболки"),
                new ClothesCategory(2L, "Верхняя одежда"));
        when(repository.findAll()).thenReturn(categories);

        List<ClothesCategory> result = service.findAll();

        assertEquals(2, result.size());
        assertEquals("Футболки", result.get(0).getName());
        verify(repository).findAll();
    }

    @Test
    @DisplayName("findAll: должен возвращать пустой список, если категорий нет")
    void findAll_WhenEmpty_ShouldReturnEmptyList() {
        when(repository.findAll()).thenReturn(List.of());

        List<ClothesCategory> result = service.findAll();

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("create: должен сохранять категорию и возвращать её с id")
    void create_ShouldSaveAndReturnCategoryWithId() {
        ClothesCategory newCategory = ClothesCategory.builder().name("Платья").build();
        ClothesCategory saved = new ClothesCategory(5L, "Платья");
        when(repository.save(newCategory)).thenReturn(saved);

        ClothesCategory result = service.create(newCategory);

        assertNotNull(result.getId());
        assertEquals(5L, result.getId());
        assertEquals("Платья", result.getName());
        verify(repository).save(newCategory);
    }
}
