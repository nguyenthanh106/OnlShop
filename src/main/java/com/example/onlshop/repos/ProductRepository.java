package com.example.onlshop.repos;

import com.example.onlshop.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

import com.example.onlshop.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @EntityGraph(attributePaths = "category")
    Optional<Product> findByIdAndIsActiveTrue(Long id);

    @EntityGraph(attributePaths = "category")
    Optional<Product> findBySlugAndIsActiveTrue(String slug);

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
