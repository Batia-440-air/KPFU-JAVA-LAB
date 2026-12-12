package ru.university.warehouse.report;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.CsvImportResult;
import ru.university.warehouse.dto.CsvImportRowError;
import ru.university.warehouse.exception.InvalidFileException;

@Service
@RequiredArgsConstructor
public class ClothesImportService {
    private final ClothesRowImporter importer;

    public CsvImportResult importCsv(InputStream inputStream) {
        List<CsvImportRowError> errors = new ArrayList<>();
        int total = 0;
        int imported = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.replace("\uFEFF", "").startsWith("title,")) {
                    continue;
                }
                if (line.isBlank()) {
                    continue;
                }
                total++;
                try {
                    String[] parts = line.split(",", -1);
                    if (parts.length != 4 && parts.length != 5) {
                        throw new InvalidFileException("Ожидаются название, категория, размер, цена и необязательное количество");
                    }
                    importer.importRow(parts[0].trim(), parts[1].trim(), parts[2].trim(),
                            new BigDecimal(parts[3].trim()), parts.length == 5 ? Integer.parseInt(parts[4].trim()) : 0);
                    imported++;
                } catch (NumberFormatException e) {
                    errors.add(new CsvImportRowError(lineNumber, line, "Проверьте числовой формат цены и количества"));
                } catch (Exception rowException) {
                    errors.add(new CsvImportRowError(lineNumber, line, rowException.getMessage()));
                }
            }
        } catch (IOException e) {
            throw new InvalidFileException("Не удалось прочитать CSV-файл: " + e.getMessage());
        }
        return new CsvImportResult(total, imported, total - imported, errors);
    }
}
