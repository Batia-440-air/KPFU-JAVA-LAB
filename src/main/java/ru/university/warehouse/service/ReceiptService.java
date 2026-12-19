package ru.university.warehouse.service;

import java.util.Map;
import java.util.TreeMap;
import java.util.List;
import java.util.UUID;

import org.hibernate.Hibernate;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import ru.university.warehouse.dto.ReceiptRequest;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.GoodsReceipt;
import ru.university.warehouse.model.ReceiptItem;
import ru.university.warehouse.model.Supplier;
import ru.university.warehouse.model.StockMovementType;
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
    private final StockMovementService stock;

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
        int before = item.getQuantity();
        item.setQuantity((int) newQuantity);
        stock.record(item, before, item.getQuantity(), StockMovementType.RECEIPT, UUID.randomUUID(), "RECEIPT");
        return receipts.save(receipt);
    }

    @Transactional(readOnly = true)
    public List<GoodsReceipt> findAll() {
        return receipts.findAll(Sort.by("id"));
    }

    @Transactional(readOnly = true)
    public GoodsReceipt getById(Long id) {
        return receipts.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Накладная не найдена"));
    }

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public GoodsReceipt update(Long id, ReceiptRequest request) {
        GoodsReceipt receipt = findForUpdate(id);
        Supplier supplier = suppliers.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Поставщик не найден"));
        if (receipt.affectsStock()) {
            Map<Long, Long> changes = reversal(receipt);
            changes.merge(request.clothesId(), (long) request.quantity(), Long::sum);
            adjustStock(changes);
        }
        Clothes item = clothes.findById(request.clothesId())
                .orElseThrow(() -> new ResourceNotFoundException("Товар не найден"));
        receipt.revise(supplier, request.receiptDate(), item, request.quantity());
        // Имя автора читается при формировании JSON после закрытия транзакции.
        Hibernate.initialize(receipt.getCreatedBy());
        receipts.flush();
        return receipt;
    }

    @Transactional
    @CacheEvict(cacheNames = "clothesCatalog", allEntries = true)
    public void delete(Long id) {
        GoodsReceipt receipt = findForUpdate(id);
        if (receipt.affectsStock()) {
            adjustStock(reversal(receipt));
        }
        receipts.delete(receipt);
    }

    private GoodsReceipt findForUpdate(Long id) {
        return receipts.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Накладная не найдена"));
    }

    private Map<Long, Long> reversal(GoodsReceipt receipt) {
        // Один и тот же порядок блокировок для накладных с несколькими товарами.
        Map<Long, Long> changes = new TreeMap<>();
        for (ReceiptItem line : receipt.getItems()) {
            changes.merge(line.getClothesId(), -(long) line.getQuantity(), Long::sum);
        }
        return changes;
    }

    private void adjustStock(Map<Long, Long> changes) {
        UUID operation = UUID.randomUUID();
        for (var entry : changes.entrySet()) {
            Clothes item = clothes.requireForUpdate(entry.getKey());
            long remaining = item.getQuantity() + entry.getValue();
            if (remaining < 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Недостаточный остаток товара «" + item.getTitle() + "».");
            }
            if (remaining > Integer.MAX_VALUE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Превышен максимальный остаток");
            }
            int before = item.getQuantity();
            item.setQuantity((int) remaining);
            if (before != remaining) {
                stock.record(item, before, (int) remaining, StockMovementType.ADJUSTMENT,
                        operation, "RECEIPT_CORRECTION");
            }
        }
    }
}
