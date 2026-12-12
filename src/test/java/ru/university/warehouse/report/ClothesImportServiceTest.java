package ru.university.warehouse.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.university.warehouse.dto.CsvImportResult;
import ru.university.warehouse.dto.CsvImportRowError;
import ru.university.warehouse.exception.InvalidFileException;

@ExtendWith(MockitoExtension.class)
class ClothesImportServiceTest {

    private static final String HEADER = "title,categoryName,size,price,quantity\n";

    @Mock
    private ClothesRowImporter importer;

    @InjectMocks
    private ClothesImportService service;

    private InputStream csv(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("importCsv: должен пропустить заголовок и импортировать все корректные строки")
    void importCsv_WhenAllRowsValid_ShouldImportAll() {
        CsvImportResult result = service.importCsv(csv(HEADER
                + "Футболка детская,Футболки,104,590.00,12\n"
                + "Комбинезон утеплённый,Верхняя одежда,98,2490.00,4\n"));

        assertEquals(2, result.totalRows());
        assertEquals(2, result.imported());
        assertEquals(0, result.failed());
        assertTrue(result.errors().isEmpty());
        verify(importer).importRow("Футболка детская", "Футболки", "104", new BigDecimal("590.00"), 12);
        verify(importer).importRow("Комбинезон утеплённый", "Верхняя одежда", "98", new BigDecimal("2490.00"), 4);
    }

    @Test
    @DisplayName("importCsv: заголовок с BOM (файл из Excel) тоже должен пропускаться")
    void importCsv_WhenHeaderHasBom_ShouldSkipHeader() {
        CsvImportResult result = service.importCsv(csv("﻿" + HEADER + "Шапка,Аксессуары,52,390.00,7\n"));

        assertEquals(1, result.totalRows());
        assertEquals(1, result.imported());
    }

    @Test
    @DisplayName("importCsv: без колонки количества остаток должен быть 0")
    void importCsv_WhenQuantityMissing_ShouldImportWithZeroQuantity() {
        CsvImportResult result = service.importCsv(csv("Платье летнее,Платья,110,1190.00\n"));

        assertEquals(1, result.imported());
        verify(importer).importRow("Платье летнее", "Платья", "110", new BigDecimal("1190.00"), 0);
    }

    @Test
    @DisplayName("importCsv: пустые строки должны пропускаться и не считаться")
    void importCsv_WhenBlankLines_ShouldSkipThem() {
        CsvImportResult result = service.importCsv(csv(HEADER + "\n   \nШапка,Аксессуары,52,390.00,7\n\n"));

        assertEquals(1, result.totalRows());
        assertEquals(1, result.imported());
    }

    @Test
    @DisplayName("importCsv: строка с неверным числом колонок попадает в ошибки")
    void importCsv_WhenWrongColumnCount_ShouldReportError() {
        CsvImportResult result = service.importCsv(csv(HEADER + "Футболка,Футболки\n"));

        assertEquals(1, result.totalRows());
        assertEquals(0, result.imported());
        assertEquals(1, result.failed());
        CsvImportRowError error = result.errors().get(0);
        assertEquals(2, error.lineNumber());
        assertEquals("Футболка,Футболки", error.rawLine());
        assertEquals("Ожидаются название, категория, размер, цена и необязательное количество", error.message());
        verify(importer, never()).importRow(anyString(), anyString(), anyString(), any(), anyInt());
    }

    @Test
    @DisplayName("importCsv: нечисловая цена или количество попадает в ошибки")
    void importCsv_WhenPriceNotNumber_ShouldReportNumberError() {
        CsvImportResult result = service.importCsv(csv(HEADER + "Футболка,Футболки,104,дорого,12\n"));

        assertEquals(1, result.failed());
        assertEquals("Проверьте числовой формат цены и количества", result.errors().get(0).message());
    }

    @Test
    @DisplayName("importCsv: ошибка в одной строке не мешает импортировать остальные")
    void importCsv_WhenOneRowRejected_ShouldContinueWithOthers() {
        // lenient: заглушка срабатывает только для строки "Брак", для остальных строк метод просто ничего не делает
        lenient().doThrow(new InvalidFileException("Проверьте цену за штуку и количество"))
                .when(importer).importRow(eq("Брак"), anyString(), anyString(), any(), anyInt());

        CsvImportResult result = service.importCsv(csv(HEADER
                + "Футболка,Футболки,104,590.00,12\n"
                + "Брак,Футболки,104,-1,12\n"
                + "Шапка,Аксессуары,52,390.00,7\n"));

        assertEquals(3, result.totalRows());
        assertEquals(2, result.imported());
        assertEquals(1, result.failed());
        assertEquals(3, result.errors().get(0).lineNumber());
        assertEquals("Проверьте цену за штуку и количество", result.errors().get(0).message());
        verify(importer, times(3)).importRow(anyString(), anyString(), anyString(), any(), anyInt());
    }

    @Test
    @DisplayName("importCsv: если файл не читается — InvalidFileException")
    void importCsv_WhenStreamFails_ShouldThrowInvalidFileException() {
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("диск недоступен");
            }
        };

        InvalidFileException exception = assertThrows(InvalidFileException.class, () -> service.importCsv(broken));

        assertTrue(exception.getMessage().startsWith("Не удалось прочитать CSV-файл"));
    }
}
