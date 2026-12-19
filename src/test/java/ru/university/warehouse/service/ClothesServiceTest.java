package ru.university.warehouse.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import ru.university.warehouse.dto.ClothesRequest;
import ru.university.warehouse.dto.ClothesResponse;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.ClothesCategory;
import ru.university.warehouse.model.ClothesStatus;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.repository.ClothesCategoryRepository;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.SupplierRepository;
import ru.university.warehouse.storage.StorageService;

@ExtendWith(MockitoExtension.class)
public class ClothesServiceTest {

    @Mock
    private ClothesRepository repository;

    @Mock
    private ClothesCategoryRepository categoryRepository;

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private StorageService storageService;

    @InjectMocks
    private ClothesService service;

    @Mock
    private StockMovementService stock;

    private ClothesCategory category;
    private Supplier supplier;
    private Clothes clothes;
    private ClothesRequest request;

    @BeforeEach
    void setUp() {
        category = new ClothesCategory();
        category.setId(1L);
        category.setName("Футболки");

        supplier = new Supplier(5L, "ООО Малыш-Текстиль", "+7 495 123-45-67");

        clothes = Clothes.builder()
                .id(10L)
                .title("Футболка детская")
                .category(category)
                .size("104")
                .quantity(12)
                .price(new BigDecimal("590.00"))
                .supplier(supplier)
                .status(ClothesStatus.IN_STOCK)
                .build();

        // Поставщик передаётся по id — сервис должен найти его в базе
        request = new ClothesRequest(
                "Футболка детская",
                "104",
                12,
                new BigDecimal("590.00"),
                new Supplier(5L, null, null),
                category.getId());
    }

    // update/delete/uploadPhoto ищут товар через requireForUpdate (с блокировкой строки).
    // Это default-метод репозитория, поэтому вызываем у мока его настоящую реализацию.
    private void requireForUpdateCallsRealMethod() {
        when(repository.requireForUpdate(any())).thenCallRealMethod();
    }

    @Test
    @DisplayName("search: должен возвращать страницу с отфильтрованными товарами")
    void search_ShouldReturnPageOfClothesResponse() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Clothes> clothesPage = new PageImpl<>(List.of(clothes), pageable, 1);

        when(repository.findAll(ArgumentMatchers.<Specification<Clothes>>any(), eq(pageable)))
                .thenReturn(clothesPage);

        Page<ClothesResponse> result = service.search(1L, ClothesStatus.IN_STOCK, "Футболка", pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        ClothesResponse response = result.getContent().get(0);
        assertEquals(clothes.getId(), response.id());
        assertEquals(clothes.getTitle(), response.title());
        assertEquals(clothes.getPrice(), response.price());
        assertEquals(clothes.getStatus(), response.status());
        assertEquals(category.getName(), response.categoryName());
        assertEquals(clothes.getSize(), response.size());

        verify(repository).findAll(ArgumentMatchers.<Specification<Clothes>>any(), eq(pageable));
    }

    @Test
    @DisplayName("findAllAvailable: должен возвращать список товаров в наличии")
    void findAllAvailable_ShouldReturnListOfAvailableClothes() {
        when(repository.findAll(ArgumentMatchers.<Specification<Clothes>>any()))
                .thenReturn(List.of(clothes));

        List<ClothesResponse> result = service.findAllAvailable();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(clothes.getId(), result.get(0).id());
        assertEquals(ClothesStatus.IN_STOCK, result.get(0).status());

        verify(repository).findAll(ArgumentMatchers.<Specification<Clothes>>any());
    }

    @Test
    @DisplayName("findById: должен возвращать DTO товара, если он найден")
    void findById_WhenExists_ShouldReturnClothesResponse() {
        when(repository.findById(10L)).thenReturn(Optional.of(clothes));

        ClothesResponse result = service.findById(10L);

        assertNotNull(result);
        assertEquals(10L, result.id());
        assertEquals("Футболка детская", result.title());
        assertEquals("Футболки", result.categoryName());
        verify(repository).findById(10L);
    }

    @Test
    @DisplayName("findById: должен выбрасывать ResourceNotFoundException, если товар не найден")
    void findById_WhenNotExists_ShouldThrowException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.findById(99L));
        assertEquals("Товар не найден", exception.getMessage());
        verify(repository).findById(99L);
    }

    @Test
    @DisplayName("create: должен создавать и сохранять товар при валидной категории и поставщике")
    void create_WhenCategoryExists_ShouldSaveAndReturnResponse() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(supplierRepository.findById(5L)).thenReturn(Optional.of(supplier));
        when(repository.save(any(Clothes.class))).thenReturn(clothes);

        ClothesResponse result = service.create(request);

        assertNotNull(result);
        assertEquals(clothes.getId(), result.id());
        assertEquals(request.title(), result.title());
        assertEquals(category.getName(), result.categoryName());

        ArgumentCaptor<Clothes> clothesCaptor = ArgumentCaptor.forClass(Clothes.class);
        verify(repository).save(clothesCaptor.capture());

        Clothes savedEntity = clothesCaptor.getValue();
        assertEquals(request.title(), savedEntity.getTitle());
        assertEquals(category, savedEntity.getCategory());
        assertEquals(supplier, savedEntity.getSupplier());
        assertEquals(request.size(), savedEntity.getSize());
        assertEquals(request.price(), savedEntity.getPrice());
        assertEquals(ClothesStatus.IN_STOCK, savedEntity.getStatus());
    }

    @Test
    @DisplayName("create: должен выбрасывать ResourceNotFoundException, если категория не найдена")
    void create_WhenCategoryNotExists_ShouldThrowException() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.create(request));
        assertEquals("Категория не найдена", exception.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("update: должен обновлять поля товара, если он найден")
    void update_WhenExists_ShouldUpdateAndReturnResponse() {
        ClothesRequest updateRequest = new ClothesRequest(
                "Футболка детская (новая)",
                "110",
                20,
                new BigDecimal("650.00"),
                null,
                category.getId());

        requireForUpdateCallsRealMethod();
        when(repository.findForUpdate(10L)).thenReturn(Optional.of(clothes));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        ClothesResponse result = service.update(updateRequest, 10L);

        assertNotNull(result);
        assertEquals(10L, result.id());
        assertEquals("Футболка детская (новая)", result.title());
        assertEquals("110", result.size());
        assertEquals(20, result.quantity());
        assertEquals(new BigDecimal("650.00"), result.price());
    }

    @Test
    @DisplayName("update: должен выбрасывать ResourceNotFoundException, если товар не найден")
    void update_WhenNotExists_ShouldThrowException() {
        requireForUpdateCallsRealMethod();
        when(repository.findForUpdate(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.update(request, 99L));
        assertEquals("Товар не найден", exception.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("delete: должен удалять товар, если он найден")
    void delete_WhenExists_ShouldDeleteClothes() {
        requireForUpdateCallsRealMethod();
        when(repository.findForUpdate(10L)).thenReturn(Optional.of(clothes));

        service.delete(10L);

        verify(repository).delete(clothes);
    }

    @Test
    @DisplayName("delete: должен выбрасывать ResourceNotFoundException, если товар не найден")
    void delete_WhenNotExists_ShouldThrowException() {
        requireForUpdateCallsRealMethod();
        when(repository.findForUpdate(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.delete(99L));
        assertEquals("Товар не найден", exception.getMessage());
        verify(repository, never()).delete(any(Clothes.class));
    }

    @Test
    @DisplayName("uploadPhoto: должен сохранять файл в StorageService и обновлять photoUrl")
    void uploadPhoto_WhenExists_ShouldStorePhotoAndUpdateUrl() {
        MultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", "image-bytes".getBytes());
        String expectedUrl = "/clothes-photos/photo.jpg";

        requireForUpdateCallsRealMethod();
        when(repository.findForUpdate(10L)).thenReturn(Optional.of(clothes));
        when(storageService.store("clothes-photos", file)).thenReturn(expectedUrl);

        String actualUrl = service.uploadPhoto(10L, file);

        assertEquals(expectedUrl, actualUrl);
        assertEquals(expectedUrl, clothes.getPhotoUrl());
        verify(storageService).store("clothes-photos", file);
    }

    @Test
    @DisplayName("uploadPhoto: должен выбрасывать ResourceNotFoundException, если товар не найден")
    void uploadPhoto_WhenNotExists_ShouldThrowException() {
        MultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", "image-bytes".getBytes());
        requireForUpdateCallsRealMethod();
        when(repository.findForUpdate(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> service.uploadPhoto(99L, file));
        assertEquals("Товар не найден", exception.getMessage());
        verify(storageService, never()).store(any(), any());
    }

}
