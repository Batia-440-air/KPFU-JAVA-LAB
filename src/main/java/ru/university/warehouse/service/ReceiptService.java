package ru.university.warehouse.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.ReceiptRequest;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.GoodsReceipt;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.model.User;
import ru.university.warehouse.repository.ClothesRepository;
import ru.university.warehouse.repository.ReceiptRepository;
import ru.university.warehouse.repository.SupplierRepository;

@Service
@RequiredArgsConstructor
public class ReceiptService {
    private final ReceiptRepository receipts;
    private final ClothesRepository clothes;
    private final SupplierRepository suppliers;

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public GoodsReceipt create(ReceiptRequest request, User employee) {
        Supplier supplier = suppliers.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Поставщик не найден"));
        Clothes item = clothes.requireForUpdate(request.clothesId());
        long newQuantity = (long) item.getQuantity() + request.quantity();
        if (newQuantity > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Превышен максимальный остаток");
        }
        GoodsReceipt receipt = new GoodsReceipt(supplier, request.receiptDate(), employee);
        receipt.addItem(item, request.quantity());
        item.setQuantity((int) newQuantity);
        return receipts.save(receipt);
    }

    @Transactional(readOnly = true)
    public GoodsReceipt getById(Long id) {
        return receipts.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Накладная не найдена"));
    }
}
