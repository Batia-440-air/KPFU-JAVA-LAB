package ru.university.warehouse.service;

import java.util.List;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.SupplierRequest;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.repository.SupplierRepository;

@Service
@RequiredArgsConstructor
public class SupplierService {
    private final SupplierRepository suppliers;

    public List<Supplier> findAll() {
        return suppliers.findAll(Sort.by("id"));
    }

    public Supplier findById(Long id) {
        return suppliers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Поставщик не найден"));
    }

    public Supplier create(SupplierRequest request) {
        Supplier supplier = new Supplier();
        apply(supplier, request);
        return suppliers.save(supplier);
    }

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public Supplier update(Long id, SupplierRequest request) {
        Supplier supplier = findById(id);
        apply(supplier, request);
        return supplier;
    }

    @Transactional
    public void delete(Long id) {
        suppliers.delete(findById(id));
    }

    private void apply(Supplier supplier, SupplierRequest request) {
        supplier.setName(request.name().trim());
        supplier.setPhone(request.phone());
    }
}
