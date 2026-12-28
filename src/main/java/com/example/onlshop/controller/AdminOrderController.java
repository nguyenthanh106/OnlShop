package com.example.onlshop.controller;

import com.example.onlshop.dto.OrderResponse;
import com.example.onlshop.dto.OrderSummaryResponse;
import com.example.onlshop.dto.PageResponse;
import com.example.onlshop.dto.UpdateOrderStatusRequest;
import com.example.onlshop.entity.OrderStatus;
import com.example.onlshop.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;

    @GetMapping
    public PageResponse<OrderSummaryResponse> getAllOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return orderService.getAllOrders(status, page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse getOrderDetail(@PathVariable Long id) {
        return orderService.getOrderDetailForAdmin(id);
    }

    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return orderService.updateOrderStatus(id, request.status());
    }
}
