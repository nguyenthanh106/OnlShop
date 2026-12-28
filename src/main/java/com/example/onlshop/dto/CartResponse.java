package com.example.onlshop.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        List<CartItemResponse> items,
        int totalItems,
        BigDecimal totalAmount
) {
    public static CartResponse from(List<CartItemResponse> items) {
        int totalItems = items.stream()
                .mapToInt(CartItemResponse::quantity)
                .sum();
        BigDecimal totalAmount = items.stream()
                .map(CartItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(items, totalItems, totalAmount);
    }
}
