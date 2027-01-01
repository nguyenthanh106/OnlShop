package com.example.onlshop.repos;

import com.example.onlshop.entity.ProductVariant;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {


    List<ProductVariant> findByProductIdAndIsActiveTrueOrderByIdAsc(Long productId);

    List<ProductVariant> findByProductIdInAndIsActiveTrueOrderByIdAsc(Collection<Long> productIds);



    @Modifying
    @Query("update ProductVariant v set v.quantity = v.quantity - :qty where v.id = :id and v.quantity >= :qty")
    int decreaseStock(@Param("id") Long id, @Param("qty") int qty);

    @Modifying
    @Query("update ProductVariant v set v.quantity = v.quantity + :qty where v.id = :id")
    void increaseStock(@Param("id") Long id, @Param("qty") int qty);

    @EntityGraph(attributePaths = {"product", "product.category"})
    Optional<ProductVariant> findWithProductByIdAndIsActiveTrue(Long id);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    boolean existsByProductIdAndSizeAndColor(Long productId, String size, String color);

    boolean existsByProductIdAndSizeAndColorAndIdNot(Long productId, String size, String color, Long id);

}
