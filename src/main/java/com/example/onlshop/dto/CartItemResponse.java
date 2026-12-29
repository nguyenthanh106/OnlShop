package com.example.onlshop.dto;

import com.example.onlshop.entity.CartItem;
import com.example.onlshop.entity.Product;
import com.example.onlshop.entity.ProductVariant;

import java.math.BigDecimal;

public record CartItemResponse(
        Long itemId,
        Long productId,
        Long variantId,
        String sku,
        String size,
        String color,
        String productName,
        String productSlug,
        String imageUrl,
        BigDecimal unitPrice,
        Integer quantity,
        Integer availableStock,
        BigDecimal lineTotal
) {
    public static CartItemResponse from(CartItem item) {
        Product p = item.getProduct();
        ProductVariant v = item.getVariant();
        BigDecimal lineTotal = v.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return new CartItemResponse(
                item.getId(),
                p.getId(),
                v.getId(),
                v.getSku(),
                v.getSize(),
                v.getColor(),
                p.getName(),
                p.getSlug(),
                v.getImageUrl() != null ? v.getImageUrl() : p.getImageUrl(),
                v.getPrice(),
                item.getQuantity(),
                v.getQuantity(),
                lineTotal
        );
    }
}