package com.example.onlshop.dto;

import com.example.onlshop.entity.Category;
import com.example.onlshop.entity.Product;
import com.example.onlshop.entity.ProductVariant;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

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
        Instant createdAt,
        List<ProductVariantResponse> variants
) {
    public static ProductResponse from(Product product, List<ProductVariant> variants) {
        Category category = product.getCategory();
        BigDecimal displayPrice = variants.stream()
                .map(ProductVariant::getPrice)
                .min(BigDecimal::compareTo)
                .orElse(product.getPrice());
        int totalStock = variants.stream()
                .mapToInt(ProductVariant::getQuantity)
                .sum();
        List<ProductVariantResponse> variantResponses = variants.stream()
                .map(ProductVariantResponse::from)
                .toList();

        return new ProductResponse(
                product.getId(),
                category.getId(),
                category.getName(),
                category.getSlug(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                displayPrice,
                variants.isEmpty() ? product.getQuantity() : totalStock,
                product.getSize(),
                product.getColor(),
                product.getImageUrl(),
                product.getIsActive(),
                product.getCreatedAt(),
                variantResponses
        );
    }
}