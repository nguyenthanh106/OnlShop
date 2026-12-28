package com.example.onlshop.service;

import com.example.onlshop.dto.*;
import com.example.onlshop.entity.CartItem;
import com.example.onlshop.entity.Product;
import com.example.onlshop.entity.User;
import com.example.onlshop.exception.BadRequestException;
import com.example.onlshop.exception.ResourceNotFoundException;
import com.example.onlshop.repos.CartItemRepository;
import com.example.onlshop.repos.ProductRepository;
import com.example.onlshop.repos.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartResponse getCart(String userEmail) {
        User user = findUserByEmail(userEmail);
        return buildCartResponse(user.getId());
    }

    @Transactional
    public CartResponse addItem(String userEmail, AddToCartRequest req) {
        User user = findUserByEmail(userEmail);
        Product product = productRepository.findByIdAndIsActiveTrue(req.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm id = " + req.productId()));

        CartItem existing = cartItemRepository.findByUserIdAndProductId(user.getId(), product.getId())
                .orElse(null);

        int targetQty = (existing == null ? 0 : existing.getQuantity()) + req.quantity();
        ensureEnoughStock(product, targetQty);

        if (existing == null) {
            CartItem created = CartItem.builder()
                    .user(user)
                    .product(product)
                    .quantity(targetQty)
                    .build();
            cartItemRepository.save(created);
        } else {
            existing.setQuantity(targetQty);
            cartItemRepository.save(existing);
        }

        return buildCartResponse(user.getId());
    }

    @Transactional
    public CartResponse updateQuantity(String userEmail, Long itemId, UpdateCartItemRequest req) {
        User user = findUserByEmail(userEmail);
        CartItem item = cartItemRepository.findByIdAndUserId(itemId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy món hàng trong giỏ id = " + itemId));

        ensureEnoughStock(item.getProduct(), req.quantity());
        item.setQuantity(req.quantity());
        cartItemRepository.save(item);

        return buildCartResponse(user.getId());
    }

    @Transactional
    public CartResponse removeItem(String userEmail, Long itemId) {
        User user = findUserByEmail(userEmail);
        CartItem item = cartItemRepository.findByIdAndUserId(itemId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy món hàng trong giỏ id = " + itemId));

        cartItemRepository.delete(item);
        return buildCartResponse(user.getId());
    }

    @Transactional
    public void clearCart(String userEmail) {
        User user = findUserByEmail(userEmail);
        cartItemRepository.deleteByUserId(user.getId());
    }

    private CartResponse buildCartResponse(Long userId) {
        List<CartItemResponse> items = cartItemRepository.findByUserIdOrderByIdAsc(userId)
                .stream()
                .map(CartItemResponse::from)
                .toList();
        return CartResponse.from(items);
    }

    private void ensureEnoughStock(Product product, int requestedQty) {
        if (requestedQty > product.getQuantity()) {
            throw new BadRequestException(
                    "Sản phẩm '" + product.getName() + "' chỉ còn " + product.getQuantity() + " trong kho"
            );
        }
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
    }
}
