package com.example.onlshop.dto;

import com.example.onlshop.entity.ProductVariant;

import java.math.BigDecimal;

public record ProductVariantResponse(
        Long id,
        Long productId,
        String sku,
        String size,
        String color,
        BigDecimal price,
        Integer quantity,
        String imageUrl,
        Boolean isActive
) {
    public static ProductVariantResponse from(ProductVariant v) {
        return new ProductVariantResponse(
                v.getId(),
                v.getProduct().getId(),
                v.getSku(),
                v.getSize(),
                v.getColor(),
                v.getPrice(),
                v.getQuantity(),
                v.getImageUrl(),
                v.getIsActive()
        );
    }
}