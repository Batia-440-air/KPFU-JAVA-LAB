package ru.university.warehouse.report;

import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.ReportProduct;
import ru.university.warehouse.repository.ClothesRepository;

@Service
@RequiredArgsConstructor
public class StockReportService {
    private final ClothesRepository clothes;

    public byte[] exportCsv() {
        var csv = new StringBuilder("\uFEFFid,title,category,supplier,price,size,quantity,status\r\n");
        for (ReportProduct item : clothes.findProductsForReport()) {
            csv.append(item.id()).append(',')
                    .append(field(item.title())).append(',')
                    .append(field(item.category())).append(',')
                    .append(field(item.supplier())).append(',')
                    .append(item.price().toPlainString()).append(',')
                    .append(field(item.size())).append(',')
                    .append(item.quantity()).append(',')
                    .append(item.status()).append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String field(String value) {
        if (value == null) {
            return "";
        }
        // Текстовые поля могут начинаться с символов формул Excel.
        String trimmed = value.stripLeading();
        if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
