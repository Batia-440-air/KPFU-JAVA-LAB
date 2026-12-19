package ru.university.warehouse.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.university.warehouse.model.SavedStockReport;

public interface SavedStockReportRepository extends JpaRepository<SavedStockReport, UUID>,
        JpaSpecificationExecutor<SavedStockReport> {}
