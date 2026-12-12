package ru.university.warehouse.dto;

public record CsvImportRowError(int lineNumber, String rawLine, String message) {

}
