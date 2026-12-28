package com.example.onlshop.service;

import com.example.onlshop.dto.PageResponse;
import com.example.onlshop.dto.ProductRequest;
import com.example.onlshop.dto.ProductResponse;
import com.example.onlshop.entity.Category;
import com.example.onlshop.entity.Product;
import com.example.onlshop.exception.DuplicateResourceException;
import com.example.onlshop.exception.ResourceNotFoundException;
import com.example.onlshop.repos.CategoryRepository;
import com.example.onlshop.repos.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "name", "price", "createdAt");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public PageResponse<ProductResponse> getProducts(
            Long categoryId,
            String keyword,
            int page,
            int size,
            String sortBy,
            String direction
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

        return PageResponse.from(productPage.map(ProductResponse::from));
    }

    public ProductResponse getById(Long id) {
        return ProductResponse.from(findActiveProduct(id));
    }

    public ProductResponse getBySlug(String slug) {
        Product product = productRepository.findBySlugAndIsActiveTrue(slug.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm slug = " + slug));
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String normalizedSlug = request.slug().trim().toLowerCase();
        if (productRepository.existsBySlug(normalizedSlug)) {
            throw new DuplicateResourceException("Slug '" + normalizedSlug + "' đã tồn tại");
        }

        Category category = findCategory(request.categoryId());

        Product product = Product.builder()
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
                .build();

        return ProductResponse.from(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findActiveProduct(id);
        String normalizedSlug = request.slug().trim().toLowerCase();

        if (productRepository.existsBySlugAndIdNot(normalizedSlug, id)) {
            throw new DuplicateResourceException("Slug '" + normalizedSlug + "' đã tồn tại");
        }

        Category category = findCategory(request.categoryId());

        product.setCategory(category);
        product.setName(request.name().trim());
        product.setSlug(normalizedSlug);
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setQuantity(request.quantity());
        product.setSize(request.size());
        product.setColor(request.color());
        product.setImageUrl(request.imageUrl());

        return ProductResponse.from(productRepository.save(product));
    }

    // Xóa mềm: giữ lại dữ liệu để không hỏng lịch sử đơn hàng cũ
    @Transactional
    public void delete(Long id) {
        Product product = findActiveProduct(id);
        product.setIsActive(false);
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