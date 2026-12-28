package com.example.onlshop.controller;

import com.example.onlshop.dto.AddToCartRequest;
import com.example.onlshop.dto.CartResponse;
import com.example.onlshop.dto.UpdateCartItemRequest;
import com.example.onlshop.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public CartResponse getCart(Authentication auth) {
        return cartService.getCart(auth.getName());
    }

    @PostMapping("/items")
    public CartResponse addItem(Authentication auth, @Valid @RequestBody AddToCartRequest request) {
        return cartService.addItem(auth.getName(), request);
    }

    @PutMapping("/items/{itemId}")
    public CartResponse updateQuantity(
            Authentication auth,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest request
    ) {
        return cartService.updateQuantity(auth.getName(), itemId, request);
    }

    @DeleteMapping("/items/{itemId}")
    public CartResponse removeItem(Authentication auth, @PathVariable Long itemId) {
        return cartService.removeItem(auth.getName(), itemId);
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(Authentication auth) {
        cartService.clearCart(auth.getName());
        return ResponseEntity.noContent().build();
    }
}
