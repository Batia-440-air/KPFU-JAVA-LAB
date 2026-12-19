package ru.university.warehouse.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import ru.university.warehouse.exception.ResourceNotFoundException;
import ru.university.warehouse.model.Store;
import ru.university.warehouse.repository.StoreRepository;

@Service
@RequiredArgsConstructor
public class StoreService {
    private final StoreRepository stores;

    public List<Store> findAll() {
        return stores.findAll(Sort.by("id"));
    }

    public Store get(Long id) {
        return stores.findById(id).orElseThrow(() -> new ResourceNotFoundException("Магазин не найден"));
    }

    public Store create(String address) {
        return stores.save(new Store(address.trim()));
    }

    @Transactional
    public Store update(Long id, String address) {
        Store store = get(id);
        store.setAddress(address.trim());
        return store;
    }

    @Transactional
    public void delete(Long id) {
        stores.delete(get(id));
    }
}
