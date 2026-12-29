package com.example.onlshop.service;

import com.example.onlshop.dto.*;
import com.example.onlshop.entity.Category;
import com.example.onlshop.entity.Product;
import com.example.onlshop.entity.ProductVariant;
import com.example.onlshop.exception.DuplicateResourceException;
import com.example.onlshop.exception.ResourceNotFoundException;
import com.example.onlshop.repos.CategoryRepository;
import com.example.onlshop.repos.ProductRepository;
import com.example.onlshop.repos.ProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "name", "price", "createdAt");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductVariantRepository variantRepository;

    public PageResponse<ProductResponse> getProducts(
            Long categoryId, String keyword, int page, int size, String sortBy, String direction
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort sort = "asc".equalsIgnoreCase(direction)
                ? Sort.by(safeSortBy).ascending()
                : Sort.by(safeSortBy).descending();

        Pageable pageable = PageRequest.of(safePage, safeSize, sort);
        String normalizedKeyword = (keyword == null) ? "" : keyword.trim();

        Page<Product> productPage = (categoryId == null)
                ? productRepository.searchActive(normalizedKeyword, pageable)
                : productRepository.searchActiveByCategory(categoryId, normalizedKeyword, pageable);

        List<Long> productIds = productPage.getContent().stream().map(Product::getId).toList();
        Map<Long, List<ProductVariant>> variantsByProduct = productIds.isEmpty()
                ? Map.of()
                : variantRepository.findByProductIdInAndIsActiveTrueOrderByIdAsc(productIds)
                .stream()
                .collect(Collectors.groupingBy(v -> v.getProduct().getId()));

        Page<ProductResponse> mapped = productPage.map(p ->
                ProductResponse.from(p, variantsByProduct.getOrDefault(p.getId(), List.of()))
        );
        return PageResponse.from(mapped);
    }

    public ProductResponse getById(Long id) {
        Product p = findActiveProduct(id);
        return ProductResponse.from(p, variantRepository.findByProductIdAndIsActiveTrueOrderByIdAsc(p.getId()));
    }

    public ProductResponse getBySlug(String slug) {
        Product p = productRepository.findBySlugAndIsActiveTrue(slug.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm slug = " + slug));
        return ProductResponse.from(p, variantRepository.findByProductIdAndIsActiveTrueOrderByIdAsc(p.getId()));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String normalizedSlug = request.slug().trim().toLowerCase();
        if (productRepository.existsBySlug(normalizedSlug)) {
            throw new DuplicateResourceException("Slug '" + normalizedSlug + "' đã tồn tại");
        }
        Category category = findCategory(request.categoryId());

        Product saved = productRepository.save(Product.builder()
                .category(category)
                .name(request.name().trim())
                .slug(normalizedSlug)
                .description(request.description())
                .price(request.price())
                .quantity(request.quantity())
                .size(request.size())
                .color(request.color())
                .imageUrl(request.imageUrl())
                .isActive(true)
                .build());

        // Tự động tạo 1 biến thể mặc định để sản phẩm có thể mua ngay
        String normSize = normalizeAttr(request.size());
        String normColor = normalizeAttr(request.color());
        ProductVariant defaultVariant = variantRepository.save(ProductVariant.builder()
                .product(saved)
                .sku("SKU-" + saved.getId() + "-DEFAULT")
                .size(normSize)
                .color(normColor)
                .price(saved.getPrice())
                .quantity(saved.getQuantity())
                .imageUrl(saved.getImageUrl())
                .isActive(true)
                .build());

        return ProductResponse.from(saved, List.of(defaultVariant));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findActiveProduct(id);
        String normalizedSlug = request.slug().trim().toLowerCase();
        if (productRepository.existsBySlugAndIdNot(normalizedSlug, id)) {
            throw new DuplicateResourceException("Slug '" + normalizedSlug + "' đã tồn tại");
        }

        product.setCategory(findCategory(request.categoryId()));
        product.setName(request.name().trim());
        product.setSlug(normalizedSlug);
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setQuantity(request.quantity());
        product.setSize(request.size());
        product.setColor(request.color());
        product.setImageUrl(request.imageUrl());

        Product saved = productRepository.save(product);
        return ProductResponse.from(saved, variantRepository.findByProductIdAndIsActiveTrueOrderByIdAsc(saved.getId()));
    }

    @Transactional
    public void delete(Long id) {
        Product product = findActiveProduct(id);
        product.setIsActive(false);
    }

    // --- CRUD BIẾN THỂ (SKU) ---

    @Transactional
    public ProductVariantResponse addVariant(Long productId, ProductVariantRequest req) {
        Product product = findActiveProduct(productId);
        String sku = req.sku().trim().toUpperCase();
        String size = normalizeAttr(req.size());
        String color = normalizeAttr(req.color());

        if (variantRepository.existsBySku(sku)) {
            throw new DuplicateResourceException("SKU '" + sku + "' đã tồn tại");
        }
        if (variantRepository.existsByProductIdAndSizeAndColor(productId, size, color)) {
            throw new DuplicateResourceException("Biến thể (" + color + " / " + size + ") đã tồn tại");
        }

        ProductVariant saved = variantRepository.save(ProductVariant.builder()
                .product(product)
                .sku(sku)
                .size(size)
                .color(color)
                .price(req.price())
                .quantity(req.quantity())
                .imageUrl(req.imageUrl())
                .isActive(true)
                .build());
        return ProductVariantResponse.from(saved);
    }

    @Transactional
    public ProductVariantResponse updateVariant(Long productId, Long variantId, ProductVariantRequest req) {
        ProductVariant variant = variantRepository.findWithProductByIdAndIsActiveTrue(variantId)
                .filter(v -> v.getProduct().getId().equals(productId))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biến thể id = " + variantId));

        String sku = req.sku().trim().toUpperCase();
        String size = normalizeAttr(req.size());
        String color = normalizeAttr(req.color());

        if (variantRepository.existsBySkuAndIdNot(sku, variantId)) {
            throw new DuplicateResourceException("SKU '" + sku + "' đã tồn tại");
        }
        if (variantRepository.existsByProductIdAndSizeAndColorAndIdNot(productId, size, color, variantId)) {
            throw new DuplicateResourceException("Biến thể (" + color + " / " + size + ") đã tồn tại");
        }

        variant.setSku(sku);
        variant.setSize(size);
        variant.setColor(color);
        variant.setPrice(req.price());
        variant.setQuantity(req.quantity());
        variant.setImageUrl(req.imageUrl());

        return ProductVariantResponse.from(variantRepository.save(variant));
    }

    @Transactional
    public void deleteVariant(Long productId, Long variantId) {
        ProductVariant variant = variantRepository.findWithProductByIdAndIsActiveTrue(variantId)
                .filter(v -> v.getProduct().getId().equals(productId))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy biến thể id = " + variantId));
        variant.setIsActive(false);
    }

    private String normalizeAttr(String value) {
        return (value == null || value.isBlank()) ? "DEFAULT" : value.trim();
    }

    private Product findActiveProduct(Long id) {
        return productRepository.findByIdAndIsActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm id = " + id));
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục id = " + categoryId));
    }
}