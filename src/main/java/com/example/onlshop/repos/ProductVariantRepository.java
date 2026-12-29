package com.example.onlshop.repos;

import com.example.onlshop.entity.ProductVariant;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductIdAndIsActiveTrueOrderByIdAsc(Long productId);

    List<ProductVariant> findByProductIdInAndIsActiveTrueOrderByIdAsc(Collection<Long> productIds);

    @EntityGraph(attributePaths = {"product", "product.category"})
    Optional<ProductVariant> findWithProductByIdAndIsActiveTrue(Long id);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    boolean existsByProductIdAndSizeAndColor(Long productId, String size, String color);

    boolean existsByProductIdAndSizeAndColorAndIdNot(Long productId, String size, String color, Long id);
}
