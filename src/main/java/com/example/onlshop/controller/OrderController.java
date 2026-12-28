package com.example.onlshop.controller;

import com.example.onlshop.dto.OrderResponse;
import com.example.onlshop.dto.OrderSummaryResponse;
import com.example.onlshop.dto.PageResponse;
import com.example.onlshop.dto.PlaceOrderRequest;
import com.example.onlshop.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            Authentication auth,
            @Valid @RequestBody PlaceOrderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.placeOrder(auth.getName(), request));
    }

    @GetMapping
    public PageResponse<OrderSummaryResponse> getMyOrders(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return orderService.getMyOrders(auth.getName(), page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse getMyOrderDetail(Authentication auth, @PathVariable Long id) {
        return orderService.getMyOrderDetail(auth.getName(), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancelMyOrder(Authentication auth, @PathVariable Long id) {
        return orderService.cancelMyOrder(auth.getName(), id);
    }
}
