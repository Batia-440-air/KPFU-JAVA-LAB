package ru.university.warehouse.repository.spec;

import org.springframework.data.jpa.domain.Specification;

import ru.university.warehouse.model.Clothes;
import ru.university.warehouse.model.ClothesStatus;

public class ClothesSpecifications {
    public static Specification<Clothes> withFilter(
            Long categoryId,
            ClothesStatus status,
            String title) {
        return Specification.allOf(
                categoryIdEquals(categoryId),
                statusEquals(status),
                titleContains(title));

    }

    private static Specification<Clothes> categoryIdEquals(Long categoryId) {

        return (root, query, cb) -> {
            if (categoryId == null)
                return null;
            return cb.equal(root.get("category").get("id"), categoryId);
        };
    }

    private static Specification<Clothes> statusEquals(ClothesStatus status) {

        return (root, query, cb) -> {
            if (status == null)
                return null;
            return cb.equal(root.get("status"), status);
        };

    }

    private static Specification<Clothes> titleContains(String title) {

        return (root, query, cb) -> {
            if (title == null || title.isBlank())
                return null;
            return cb.like(cb.lower(root.get("title")), cb.lower(cb.literal("%" + title.trim() + "%")));
        };

    }
}
