package com.example.onlshop.service;

import com.example.onlshop.dto.*;
import com.example.onlshop.entity.*;
import com.example.onlshop.exception.BadRequestException;
import com.example.onlshop.exception.ResourceNotFoundException;
import com.example.onlshop.repos.CartItemRepository;
import com.example.onlshop.repos.OrderRepository;
import com.example.onlshop.repos.ProductVariantRepository;
import com.example.onlshop.repos.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private static final DateTimeFormatter CODE_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final ProductVariantRepository variantRepository;
    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;

    @Transactional
    public OrderResponse placeOrder(String userEmail, PlaceOrderRequest req) {
        User user = findUserByEmail(userEmail);
        List<CartItem> cartItems = cartItemRepository.findByUserIdOrderByIdAsc(user.getId());

        if (cartItems.isEmpty()) {
            throw new BadRequestException("Giỏ hàng đang trống, không thể đặt hàng");
        }

        Order order = Order.builder()
                .user(user)
                .orderCode(generateOrderCode())
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .receiverName(req.receiverName().trim())
                .receiverPhone(req.receiverPhone().trim())
                .shippingAddress(req.shippingAddress().trim())
                .note(req.note())
                .items(new ArrayList<>())
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            ProductVariant variant = cartItem.getVariant();
            int qty = cartItem.getQuantity();

            if (!Boolean.TRUE.equals(product.getIsActive()) || !Boolean.TRUE.equals(variant.getIsActive())) {
                throw new BadRequestException("Sản phẩm '" + product.getName() + "' hiện đã ngừng bán");
            }
            if (qty > variant.getQuantity()) {
                throw new BadRequestException(
                        product.getName() + " (" + variant.getColor() + " / " + variant.getSize()
                                + ") chỉ còn " + variant.getQuantity() + " trong kho"
                );
            }

            // Trừ tồn kho đúng biến thể (SKU) trong cùng @Transactional
            if (variantRepository.decreaseStock(variant.getId(), qty) == 0) {
                throw new BadRequestException(product.getName() + " không còn đủ hàng");
            }

            BigDecimal lineTotal = variant.getPrice().multiply(BigDecimal.valueOf(qty));
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .variant(variant)
                    .sku(variant.getSku())
                    .size(variant.getSize())
                    .color(variant.getColor())
                    .productName(product.getName())
                    .unitPrice(variant.getPrice())
                    .quantity(qty)
                    .lineTotal(lineTotal)
                    .build();

            order.getItems().add(orderItem);
            totalAmount = totalAmount.add(lineTotal);
        }

        order.setTotalAmount(totalAmount);
        Order savedOrder = orderRepository.save(order);

        // Xóa sạch giỏ hàng sau khi tạo đơn thành công
        cartItemRepository.deleteByUserId(user.getId());

        return OrderResponse.from(savedOrder);
    }

    public PageResponse<OrderSummaryResponse> getMyOrders(String userEmail, int page, int size) {
        User user = findUserByEmail(userEmail);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Order> orderPage = orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);
        return PageResponse.from(orderPage.map(OrderSummaryResponse::from));
    }

    public OrderResponse getMyOrderDetail(String userEmail, Long orderId) {
        User user = findUserByEmail(userEmail);
        Order order = orderRepository.findWithItemsByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng id = " + orderId));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancelMyOrder(String userEmail, Long orderId) {
        User user = findUserByEmail(userEmail);
        Order order = orderRepository.findWithItemsByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng id = " + orderId));

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BadRequestException("Chỉ có thể hủy đơn khi đang ở trạng thái PENDING");
        }

        order.setStatus(OrderStatus.CANCELLED);
        restoreStock(order);
        return OrderResponse.from(order);
    }

    // --- Dành cho ADMIN ---

    public PageResponse<OrderSummaryResponse> getAllOrders(OrderStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Order> orderPage = (status == null)
                ? orderRepository.findAllByOrderByCreatedAtDesc(pageable)
                : orderRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        return PageResponse.from(orderPage.map(OrderSummaryResponse::from));
    }

    public OrderResponse getOrderDetailForAdmin(Long orderId) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng id = " + orderId));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus nextStatus) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng id = " + orderId));

        OrderStatus current = order.getStatus();
        if (current == nextStatus) {
            return OrderResponse.from(order);
        }

        boolean validTransition = switch (current) {
            case PENDING -> nextStatus == OrderStatus.CONFIRMED || nextStatus == OrderStatus.CANCELLED;
            case CONFIRMED -> nextStatus == OrderStatus.SHIPPING || nextStatus == OrderStatus.CANCELLED;
            case SHIPPING -> nextStatus == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };

        if (!validTransition) {
            throw new BadRequestException("Không thể chuyển trạng thái đơn từ " + current + " sang " + nextStatus);
        }

        order.setStatus(nextStatus);
        if (nextStatus == OrderStatus.CANCELLED) {
            restoreStock(order);
        }
        return OrderResponse.from(order);
    }

    private void restoreStock(Order order) {
        for (OrderItem item : order.getItems()) {
            ProductVariant variant = item.getVariant();
            if (variant != null) {
                variantRepository.increaseStock(variant.getId(), item.getQuantity());
            }
        }
    }

    private String generateOrderCode() {
        String ts = CODE_TIME_FMT.format(Instant.now());
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "ORD-" + ts + "-" + suffix;
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
    }
}
