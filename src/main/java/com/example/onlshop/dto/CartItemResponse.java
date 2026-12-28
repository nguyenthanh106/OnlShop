package com.example.onlshop.dto;

import com.example.onlshop.entity.CartItem;
import com.example.onlshop.entity.Product;

import java.math.BigDecimal;

public record CartItemResponse(
        Long itemId,
        Long productId,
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
        BigDecimal lineTotal = p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return new CartItemResponse(
                item.getId(),
                p.getId(),
                p.getName(),
                p.getSlug(),
                p.getImageUrl(),
                p.getPrice(),
                item.getQuantity(),
                p.getQuantity(),
                lineTotal
        );
    }
}
