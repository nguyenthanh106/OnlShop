package com.example.onlshop.service;

import com.example.onlshop.dto.*;
import com.example.onlshop.entity.CartItem;
import com.example.onlshop.entity.Product;
import com.example.onlshop.entity.ProductVariant;
import com.example.onlshop.entity.User;
import com.example.onlshop.exception.BadRequestException;
import com.example.onlshop.exception.ResourceNotFoundException;
import com.example.onlshop.repos.CartItemRepository;
import com.example.onlshop.repos.ProductRepository;
import com.example.onlshop.repos.UserRepository;
import com.example.onlshop.repos.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartService {

    private final ProductVariantRepository variantRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;

    public CartResponse getCart(String userEmail) {
        User user = findUserByEmail(userEmail);
        return buildCartResponse(user.getId());
    }

    @Transactional
    public CartResponse addItem(String userEmail, AddToCartRequest req) {
        User user = findUserByEmail(userEmail);
        ProductVariant variant = variantRepository.findWithProductByIdAndIsActiveTrue(req.variantId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biến thể id = " + req.variantId()));
        Product product = variant.getProduct();

        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new BadRequestException("Sản phẩm '" + product.getName() + "' hiện đã ngừng bán");
        }

        CartItem existing = cartItemRepository.findByUserIdAndVariantId(user.getId(), variant.getId())
                .orElse(null);

        int targetQty = (existing == null ? 0 : existing.getQuantity()) + req.quantity();
        if (existing != null && targetQty > variant.getQuantity()) {
            throw new BadRequestException(
                    "Giỏ hàng đã có " + existing.getQuantity() + " sản phẩm này, kho chỉ còn "
                            + variant.getQuantity() + " nên không thể thêm " + req.quantity());
        }
        ensureEnoughStock(product.getName(), variant, targetQty);

        if (existing == null) {
            cartItemRepository.save(CartItem.builder()
                    .user(user)
                    .product(product)
                    .variant(variant)
                    .quantity(targetQty)
                    .build());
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

        ensureEnoughStock(item.getProduct().getName(), item.getVariant(), req.quantity());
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

    private void ensureEnoughStock(String productName, ProductVariant variant, int requestedQty) {
        if (requestedQty > variant.getQuantity()) {
            throw new BadRequestException(
                    productName + " (" + variant.getColor() + " / " + variant.getSize()
                            + ") chỉ còn " + variant.getQuantity() + " trong kho"
            );
        }
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản"));
    }
}
