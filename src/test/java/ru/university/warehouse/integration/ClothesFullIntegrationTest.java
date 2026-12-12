package ru.university.warehouse.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.Objects;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import ru.university.warehouse.dto.ClothesRequest;
import ru.university.warehouse.dto.ClothesResponse;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.ClothesCategory;
import ru.university.warehouse.model.ClothesStatus;
import ru.university.warehouse.repository.ClothesCategoryRepository;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.ReceiptRepository;
import ru.university.warehouse.storage.StorageService;
import tools.jackson.databind.ObjectMapper;

/**
 * Полный интеграционный тест: поднимается всё приложение и настоящая база PostgreSQL
 * (та же, что в application.yaml — перед запуском поднимите её: docker compose up -d).
 * Тест работает в транзакции, поэтому после него все изменения в базе откатываются.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "admin", authorities = {
        "CLOTHES:READ",
        "CLOTHES:WRITE",
        "CLOTHES:DELETE"
})
class ClothesFullIntegrationTest {

    private static final String BASE_URL = "/api/clothes";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClothesRepository clothesRepository;

    @Autowired
    private ClothesCategoryRepository categoryRepository;

    @Autowired
    private ReceiptRepository receiptRepository;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private StorageService storageService;

    private ClothesCategory savedCategory;

    @BeforeEach
    void setUp() {
        // накладные ссылаются на товары, поэтому удаляем их первыми
        receiptRepository.deleteAll();
        clothesRepository.deleteAll();
        categoryRepository.deleteAll();
        // Hibernate откладывает DELETE до конца транзакции, а INSERT новой категории
        // выполняет сразу. Без flush() вставка "Верхняя одежда" столкнётся
        // со старой записью с таким же названием (уникальное поле name).
        categoryRepository.flush();

        if (cacheManager.getCache("clothesCatalog") != null) {
            Objects.requireNonNull(cacheManager.getCache("clothesCatalog")).clear();
        }

        ClothesCategory category = new ClothesCategory();
        category.setName("Верхняя одежда");
        savedCategory = categoryRepository.save(category);
    }

    private RequestPostProcessor adminUser() {
        return user("admin").authorities(
                new SimpleGrantedAuthority("CLOTHES:READ"),
                new SimpleGrantedAuthority("CLOTHES:WRITE"),
                new SimpleGrantedAuthority("CLOTHES:DELETE"));
    }

    @Test
    @DisplayName("Полный цикл: создание -> поиск по спецификации -> обновление -> фото -> удаление")
    void fullCrudAndSpecificationFlow() throws Exception {
        // 1. Создание товара
        ClothesRequest createRequest = new ClothesRequest(
                "Комбинезон утеплённый",
                "98",
                4,
                new BigDecimal("2490.00"),
                null,
                savedCategory.getId());

        String responseJson = mockMvc.perform(post(BASE_URL)
                .with(adminUser())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Комбинезон утеплённый"))
                .andExpect(jsonPath("$.categoryName").value("Верхняя одежда"))
                .andReturn().getResponse().getContentAsString();

        ClothesResponse created = objectMapper.readValue(responseJson, ClothesResponse.class);
        assertThat(clothesRepository.findById(created.id())).isPresent();

        // 2. Поиск через ClothesSpecifications
        mockMvc.perform(get(BASE_URL)
                .with(adminUser())
                .param("categoryId", savedCategory.getId().toString())
                .param("status", "IN_STOCK")
                .param("title", "комбинезон"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].size").value("98"));

        // 3. Обновление товара (id как query-параметр согласно ClothesApi)
        ClothesRequest updateRequest = new ClothesRequest(
                "Комбинезон утеплённый (Обновленный)",
                "104",
                6,
                new BigDecimal("2690.00"),
                null,
                savedCategory.getId());

        mockMvc.perform(put(BASE_URL)
                .with(adminUser())
                .param("id", created.id().toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Комбинезон утеплённый (Обновленный)"))
                .andExpect(jsonPath("$.price").value(2690.00));

        // 4. Загрузка фото
        MockMultipartFile photo = new MockMultipartFile(
                "file", "overall.png", MediaType.IMAGE_PNG_VALUE, "img".getBytes());
        when(storageService.store(eq("clothes-photos"), any())).thenReturn("/clothes-photos/overall.png");

        mockMvc.perform(multipart(BASE_URL + "/{id}/photo", created.id())
                .file(photo)
                .with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(content().string("/clothes-photos/overall.png"));

        Clothes inDb = clothesRepository.findById(created.id()).orElseThrow();
        assertThat(inDb.getPhotoUrl()).isEqualTo("/clothes-photos/overall.png");

        // 5. Удаление товара (id как query-параметр согласно ClothesApi)
        mockMvc.perform(delete(BASE_URL)
                .with(adminUser())
                .param("id", created.id().toString()))
                .andExpect(status().isNoContent());

        assertThat(clothesRepository.findById(created.id())).isEmpty();
    }

    @Test
    @DisplayName("Кэширование: findAllAvailable должен кэшироваться и сбрасываться при создании")
    void caching_ShouldCacheAvailableAndEvictOnCreate() throws Exception {
        clothesRepository.save(Clothes.builder()
                .title("Куртка демисезонная")
                .category(savedCategory)
                .size("110")
                .quantity(3)
                .price(new BigDecimal("3290.00"))
                .status(ClothesStatus.IN_STOCK)
                .build());

        mockMvc.perform(get(BASE_URL + "/available").with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        assertThat(cacheManager.getCache("clothesCatalog")).isNotNull();
        assertThat(cacheManager.getCache("clothesCatalog").get("available")).isNotNull();

        ClothesRequest secondRequest = new ClothesRequest(
                "Куртка зимняя",
                "116",
                2,
                new BigDecimal("4590.00"),
                null,
                savedCategory.getId());

        mockMvc.perform(post(BASE_URL)
                .with(adminUser())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(secondRequest)))
                .andExpect(status().isOk());

        mockMvc.perform(get(BASE_URL + "/available").with(adminUser()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
