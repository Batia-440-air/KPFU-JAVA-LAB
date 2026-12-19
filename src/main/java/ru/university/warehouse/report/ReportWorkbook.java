package ru.university.warehouse.report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

/** Однолистовой отчёт XLSX с числовыми ячейками и текстовыми названиями. */
final class ReportWorkbook {
    private ReportWorkbook() {}

    static byte[] write(SavedReportService.Result report) {
        var bytes = new ByteArrayOutputStream();
        try (var file = new ZipOutputStream(bytes)) {
            part(file, "[Content_Types].xml", """
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                      <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                      <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                      <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                    </Types>
                    """);
            part(file, "_rels/.rels", """
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                    </Relationships>
                    """);
            part(file, "xl/workbook.xml", """
                    <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
                      xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                      <sheets><sheet name="Склад" sheetId="1" r:id="rId1"/></sheets>
                    </workbook>
                    """);
            part(file, "xl/_rels/workbook.xml.rels", """
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                    </Relationships>
                    """);
            file.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
            XMLStreamWriter xml = XMLOutputFactory.newFactory().createXMLStreamWriter(file, "UTF-8");
            xml.writeStartDocument("UTF-8", "1.0");
            xml.writeStartElement("worksheet");
            xml.writeDefaultNamespace("http://schemas.openxmlformats.org/spreadsheetml/2006/main");
            xml.writeStartElement("sheetData");
            row(xml, report.type().name(), report.periodFrom().toString(), report.periodTo().toString());
            row(xml, "ID", "Товар", "Начальный остаток", "Поступило", "Выдано", "Корректировки",
                    "Конечный остаток", "Порог", "Статус");
            for (var item : report.products()) {
                row(xml, item.productId(), item.title(), item.openingStock(), item.received(), item.issued(),
                        item.adjustments(), item.stockQuantity(), item.minStockQuantity(), item.stockStatus());
            }
            xml.writeEndElement();
            xml.writeEndElement();
            xml.writeEndDocument();
            xml.flush();
            file.closeEntry();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        } catch (XMLStreamException ex) {
            throw new IllegalStateException("Не удалось записать XML листа Excel", ex);
        }
        return bytes.toByteArray();
    }

    private static void part(ZipOutputStream file, String path, String contents) throws IOException {
        file.putNextEntry(new ZipEntry(path));
        file.write(contents.getBytes(StandardCharsets.UTF_8));
        file.closeEntry();
    }

    private static void row(XMLStreamWriter xml, Object... values) throws XMLStreamException {
        xml.writeStartElement("row");
        for (Object value : values) {
            xml.writeStartElement("c");
            if (value instanceof Number) {
                xml.writeStartElement("v");
                xml.writeCharacters(value.toString());
            } else {
                xml.writeAttribute("t", "inlineStr");
                xml.writeStartElement("is");
                xml.writeStartElement("t");
                xml.writeCharacters(value.toString().replaceAll("[\\p{Cntrl}&&[^\\r\\n\\t]]", ""));
                xml.writeEndElement();
            }
            xml.writeEndElement();
            xml.writeEndElement();
        }
        xml.writeEndElement();
    }
}
