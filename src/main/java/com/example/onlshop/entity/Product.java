package com.example.onlshop.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "products")
public class Product {

    // Getter và Setter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    private String name;

    @Column(nullable = false, unique = true, length = 220)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Positive(message = "Giá phải lớn hơn 0")
    private BigDecimal price;

    private String size;      // S, M, L, XL
    private String color;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "stock_quantity", nullable = false)
    @Min(value = 0, message = "Số lượng không được âm")
    private Integer quantity;

    @PrePersist
    void prePersist() {
        if (isActive == null) isActive = true;
        if (quantity == null) quantity = 0;
        if (createdAt == null) createdAt = Instant.now();
    }

}

