package com.example.onlshop.dto;

import com.example.onlshop.entity.Category;
import com.example.onlshop.entity.Product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        Long categoryId,
        String categoryName,
        String categorySlug,
        String name,
        String slug,
        String description,
        BigDecimal price,
        Integer quantity,
        String size,
        String color,
        String imageUrl,
        Boolean isActive,
        Instant createdAt
) {
    public static ProductResponse from(Product product) {
        Category category = product.getCategory();
        return new ProductResponse(
                product.getId(),
                category.getId(),
                category.getName(),
                category.getSlug(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getPrice(),
                product.getQuantity(),
                product.getSize(),
                product.getColor(),
                product.getImageUrl(),
                product.getIsActive(),
                product.getCreatedAt()
        );
    }
}
