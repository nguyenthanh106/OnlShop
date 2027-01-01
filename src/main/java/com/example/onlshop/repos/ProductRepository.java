package com.example.onlshop.repos;

import com.example.onlshop.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

import java.util.Optional;

import com.example.onlshop.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @EntityGraph(attributePaths = "category")
    Optional<Product> findByIdAndIsActiveTrue(Long id);

    @EntityGraph(attributePaths = "category")
    Optional<Product> findBySlugAndIsActiveTrue(String slug);

    @Modifying
    @Query("update ProductVariant v set v.quantity = v.quantity - :qty where v.id = :id and v.quantity >= :qty")
    int decreaseStock(@Param("id") Long id, @Param("qty") int qty);

    @Modifying
    @Query("update ProductVariant v set v.quantity = v.quantity + :qty where v.id = :id")

    void increaseStock(@Param("id") Long id, @Param("qty") int qty);
    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    @Query(
            value = """
                    SELECT p FROM Product p
                    JOIN FETCH p.category c
                    WHERE p.isActive = true
                      AND LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    """,
            countQuery = """
                    SELECT COUNT(p) FROM Product p
                    WHERE p.isActive = true
                      AND LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    """
    )
    Page<Product> searchActive(@Param("keyword") String keyword, Pageable pageable);

    @Query(
            value = """
                    SELECT p FROM Product p
                    JOIN FETCH p.category c
                    WHERE p.isActive = true
                      AND c.id = :categoryId
                      AND LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    """,
            countQuery = """
                    SELECT COUNT(p) FROM Product p
                    WHERE p.isActive = true
                      AND p.category.id = :categoryId
                      AND LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    """
    )
    Page<Product> searchActiveByCategory(
            @Param("categoryId") Long categoryId,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
