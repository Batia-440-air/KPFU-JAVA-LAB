package ru.university.warehouse.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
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
import ru.university.warehouse.service.ClothesCategoryService;

@ExtendWith(MockitoExtension.class)
class ClothesCategoryControllerTest {

    @Mock
    private ClothesCategoryService service;

    @InjectMocks
    private ClothesCategoryController controller;

    @Test
    @DisplayName("getAll: должен вызывать service.findAll и возвращать список категорий")
    void getAll_ShouldReturnCategoriesFromService() {
        List<ClothesCategory> categories = List.of(
                new ClothesCategory(1L, "Футболки"),
                new ClothesCategory(2L, "Верхняя одежда"));
        when(service.findAll()).thenReturn(categories);

        List<ClothesCategory> result = controller.getAll();

        assertEquals(categories, result);
        verify(service).findAll();
    }

    @Test
    @DisplayName("getAll: должен возвращать пустой список, если категорий нет")
    void getAll_WhenNoCategories_ShouldReturnEmptyList() {
        when(service.findAll()).thenReturn(List.of());

        assertTrue(controller.getAll().isEmpty());
    }

    @Test
    @DisplayName("create: должен вызывать service.create и возвращать созданную категорию")
    void create_ShouldReturnCreatedCategory() {
        ClothesCategory request = ClothesCategory.builder().name("Платья").build();
        ClothesCategory created = new ClothesCategory(3L, "Платья");
        when(service.create(request)).thenReturn(created);

        ClothesCategory result = controller.create(request);

        assertSame(created, result);
        assertEquals(3L, result.getId());
        verify(service).create(request);
    }
}
