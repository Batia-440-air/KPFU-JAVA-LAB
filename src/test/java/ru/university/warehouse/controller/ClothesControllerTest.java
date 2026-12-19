package ru.university.warehouse.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import ru.university.warehouse.dto.ClothesRequest;
import ru.university.warehouse.dto.ClothesResponse;
import ru.university.warehouse.dto.CsvImportResult;
import ru.university.warehouse.model.ClothesStatus;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.report.ClothesImportService;
import ru.university.warehouse.service.ClothesService;

@ExtendWith(MockitoExtension.class)
class ClothesControllerTest {

    @Mock
    private ClothesService service;

    @Mock
    private ClothesImportService importService;

    @InjectMocks
    private ClothesController controller;

    private ClothesResponse sampleResponse;
    private ClothesRequest sampleRequest;

    @BeforeEach
    void setUp() {
        Supplier supplier = new Supplier(1L, "ООО Малыш-Текстиль", "+7 495 123-45-67");

        sampleResponse = new ClothesResponse(
                10L,
                "Футболка детская",
                "104",
                12,
                new BigDecimal("590.00"),
                supplier,
                ClothesStatus.IN_STOCK,
                1L,
                "Футболки",
                null);

        // Порядок полей: title, size, quantity, price, supplier, categoryId
        sampleRequest = new ClothesRequest(
                "Футболка детская",
                "104",
                12,
                new BigDecimal("590.00"),
                supplier,
                1L);
    }

    @Test
    @DisplayName("getAll: должен вызывать service.search и возвращать страницу")
    void getAll_ShouldReturnPageFromService() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<ClothesResponse> expectedPage = new PageImpl<>(List.of(sampleResponse));

        when(service.search(1L, ClothesStatus.IN_STOCK, "Футболка", pageable)).thenReturn(expectedPage);

        Page<ClothesResponse> result = controller.getAll(1L, ClothesStatus.IN_STOCK, "Футболка",
                null, null, null, pageable);

        assertEquals(expectedPage, result);
        verify(service).search(1L, ClothesStatus.IN_STOCK, "Футболка", pageable);
    }

    @Test
    @DisplayName("get: должен вызывать service.findById и возвращать объект")
    void get_ShouldReturnClothesById() {
        when(service.findById(10L)).thenReturn(sampleResponse);

        ClothesResponse result = controller.get(10L);

        assertEquals(sampleResponse, result);
        verify(service).findById(10L);
    }

    @Test
    @DisplayName("getAllAvailable: должен вызывать service.findAllAvailable и возвращать список")
    void getAllAvailable_ShouldReturnAvailableList() {
        List<ClothesResponse> expectedList = List.of(sampleResponse);
        when(service.findAllAvailable()).thenReturn(expectedList);

        List<ClothesResponse> result = controller.getAllAvailable();

        assertEquals(expectedList, result);
        verify(service).findAllAvailable();
    }

    @Test
    @DisplayName("create: должен вызывать service.create и возвращать созданный объект")
    void create_ShouldReturnCreatedClothes() {
        when(service.create(sampleRequest)).thenReturn(sampleResponse);

        ClothesResponse result = controller.create(sampleRequest);

        assertEquals(sampleResponse, result);
        verify(service).create(sampleRequest);
    }

    @Test
    @DisplayName("update: должен вызывать service.update и возвращать обновленный объект")
    void update_ShouldReturnUpdatedClothes() {
        when(service.update(sampleRequest, 10L)).thenReturn(sampleResponse);

        ClothesResponse result = controller.update(sampleRequest, 10L);

        assertEquals(sampleResponse, result);
        verify(service).update(sampleRequest, 10L);
    }

    @Test
    @DisplayName("uploadPhoto: должен вызывать service.uploadPhoto и возвращать URL")
    void uploadPhoto_ShouldReturnPhotoUrl() {
        MultipartFile file = new MockMultipartFile("file", "test.png", "image/png", new byte[] { 1, 2, 3 });
        String expectedUrl = "/clothes-photos/test.png";

        when(service.uploadPhoto(10L, file)).thenReturn(expectedUrl);

        String result = controller.uploadPhoto(10L, file);

        assertEquals(expectedUrl, result);
        verify(service).uploadPhoto(10L, file);
    }

    @Test
    @DisplayName("importCsv: должен передавать InputStream в importService и возвращать результат")
    void importCsv_WhenValidFile_ShouldReturnImportResult() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        InputStream inputStream = new ByteArrayInputStream(
                "title,categoryName,size,price,quantity\nФутболка,Футболки,104,590.00,12".getBytes());
        CsvImportResult expectedResult = new CsvImportResult(1, 1, 0, List.of());

        when(file.getInputStream()).thenReturn(inputStream);
        when(importService.importCsv(inputStream)).thenReturn(expectedResult);

        CsvImportResult result = controller.importCsv(file);

        assertEquals(expectedResult, result);
        verify(importService).importCsv(inputStream);
    }

    @Test
    @DisplayName("importCsv: должен оборачивать IOException в UncheckedIOException")
    void importCsv_WhenIOExceptionOccurs_ShouldThrowUncheckedIOException() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getInputStream()).thenThrow(new IOException("Ошибка чтения файла"));

        assertThrows(UncheckedIOException.class, () -> controller.importCsv(file));
        verifyNoInteractions(importService);
    }

    @Test
    @DisplayName("delete: должен вызывать service.delete и возвращать 204 No Content")
    void delete_ShouldCallServiceAndReturnNoContent() {
        doNothing().when(service).delete(10L);

        ResponseEntity<Void> response = controller.delete(10L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());
        verify(service).delete(10L);
    }
}
