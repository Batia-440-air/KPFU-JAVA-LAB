package ru.university.warehouse.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ru.university.warehouse.controller.ClothesController;
import ru.university.warehouse.dto.ClothesRequest;
import ru.university.warehouse.dto.ClothesResponse;
import ru.university.warehouse.dto.CsvImportResult;
import ru.university.warehouse.jwt.JwtAuthFilter;
import ru.university.warehouse.model.ClothesStatus;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.report.ClothesImportService;
import ru.university.warehouse.service.ClothesService;
import ru.university.warehouse.service.StockAnalyticsService;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = ClothesController.class, excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class))
@WithMockUser(username = "admin", authorities = { "CLOTHES:READ", "CLOTHES:WRITE", "CLOTHES:DELETE" })
class ClothesControllerIntegrationTest {

        private static final String BASE_URL = "/api/clothes";

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @MockitoBean
        private ClothesService service;

        @MockitoBean
        private StockAnalyticsService analytics;

        @MockitoBean
        private ClothesImportService importService;

        @MockitoBean
        private CacheManager cacheManager;

        private final Supplier supplier = new Supplier(1L, "ООО Малыш-Текстиль", "+7 495 123-45-67");

        private ClothesResponse response(Long id, String title, String size, String price) {
                return new ClothesResponse(id, title, size, 10, new BigDecimal(price), supplier,
                                ClothesStatus.IN_STOCK, 1L, "Футболки", null);
        }

        @Test
        @DisplayName("POST /api/clothes: должен вернуть 200 OK при валидном запросе")
        void create_WhenValidRequest_ShouldReturn200() throws Exception {
                ClothesRequest request = new ClothesRequest(
                                "Футболка детская",
                                "104",
                                10,
                                new BigDecimal("590.00"),
                                supplier,
                                1L);

                when(service.create(any(ClothesRequest.class)))
                                .thenReturn(response(10L, "Футболка детская", "104", "590.00"));

                mockMvc.perform(post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(10L))
                                .andExpect(jsonPath("$.title").value("Футболка детская"))
                                .andExpect(jsonPath("$.price").value(590.00))
                                .andExpect(jsonPath("$.size").value("104"));
        }

        @Test
        @DisplayName("POST /api/clothes: должен вернуть 400 Bad Request при невалидных полях")
        void create_WhenInvalidRequest_ShouldReturn400() throws Exception {
                ClothesRequest invalidRequest = new ClothesRequest(
                                "   ",
                                "",
                                -5,
                                new BigDecimal("-10.00"),
                                null,
                                null);

                mockMvc.perform(post(BASE_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(invalidRequest)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.status").value(400));

                verifyNoInteractions(service);
        }

        @Test
        @DisplayName("GET /api/clothes: должен корректно парсить параметры фильтрации и пагинации")
        void getAll_ShouldPassFiltersToService() throws Exception {
                ClothesResponse item = response(1L, "Комбинезон", "98", "2490.00");
                when(service.search(eq(2L), eq(ClothesStatus.IN_STOCK), eq("Комбинезон"), any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(item)));

                mockMvc.perform(get(BASE_URL)
                                .param("categoryId", "2")
                                .param("status", "IN_STOCK")
                                .param("title", "Комбинезон")
                                .param("page", "0")
                                .param("size", "5"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content[0].title").value("Комбинезон"));
        }

        @Test
        @DisplayName("GET /api/clothes/available: должен возвращать список товаров в наличии")
        void getAllAvailable_ShouldReturnList() throws Exception {
                when(service.findAllAvailable()).thenReturn(List.of(response(1L, "Комбинезон", "98", "2490.00")));

                mockMvc.perform(get(BASE_URL + "/available"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.length()").value(1))
                                .andExpect(jsonPath("$[0].id").value(1L));
        }

        @Test
        @DisplayName("PUT /api/clothes: должен обновлять товар (id передается как query-параметр)")
        void update_ShouldReturnUpdatedClothes() throws Exception {
                ClothesRequest request = new ClothesRequest(
                                "Платье летнее",
                                "110",
                                10,
                                new BigDecimal("1190.00"),
                                supplier,
                                1L);

                when(service.update(any(ClothesRequest.class), eq(10L)))
                                .thenReturn(response(10L, "Платье летнее", "110", "1190.00"));

                mockMvc.perform(put(BASE_URL)
                                .param("id", "10")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(10L))
                                .andExpect(jsonPath("$.title").value("Платье летнее"));
        }

        @Test
        @DisplayName("POST /api/clothes/{id}/photo: должен принимать MultipartFile")
        void uploadPhoto_ShouldReturnUrl() throws Exception {
                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "tshirt.jpg",
                                MediaType.IMAGE_JPEG_VALUE,
                                "fake-image-content".getBytes());

                when(service.uploadPhoto(eq(10L), any())).thenReturn("/clothes-photos/tshirt.jpg");

                mockMvc.perform(multipart(BASE_URL + "/{id}/photo", 10L)
                                .file(file))
                                .andExpect(status().isOk())
                                .andExpect(content().string("/clothes-photos/tshirt.jpg"));
        }

        @Test
        @DisplayName("POST /api/clothes/import: должен принимать CSV файл и возвращать CsvImportResult")
        void importCsv_ShouldReturnImportResult() throws Exception {
                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "catalog.csv",
                                "text/csv",
                                "title,categoryName,size,price,quantity\nФутболка,Футболки,104,590.00,12".getBytes());
                when(importService.importCsv(any(InputStream.class)))
                                .thenReturn(new CsvImportResult(1, 1, 0, List.of()));

                mockMvc.perform(multipart(BASE_URL + "/import")
                                .file(file))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.imported").value(1));

                verify(importService).importCsv(any(InputStream.class));
        }

        @Test
        @DisplayName("DELETE /api/clothes: должен вернуть 204 No Content (id передается как query-параметр)")
        void delete_ShouldReturn204() throws Exception {
                doNothing().when(service).delete(10L);

                mockMvc.perform(delete(BASE_URL)
                                .param("id", "10"))
                                .andExpect(status().isNoContent());
        }
}
