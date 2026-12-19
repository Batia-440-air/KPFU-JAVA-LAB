package ru.university.warehouse.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class WarehouseDates {
    private final ZoneId zone;

    public WarehouseDates(@Value("${app.warehouse.zone:Europe/Moscow}") String zone) {
        this.zone = ZoneId.of(zone);
    }

    public LocalDate today() {
        return LocalDate.now(zone);
    }

    public Instant start(LocalDate date) {
        return date.atStartOfDay(zone).toInstant();
    }

    public void validate(LocalDate from, LocalDate to) {
        if (to != null && (to.equals(LocalDate.MAX) || (from != null && to.isBefore(from)))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Укажите корректный период");
        }
    }
}
