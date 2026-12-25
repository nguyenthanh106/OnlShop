package com.example.onlshop.entity;


import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Setter
@Getter
@Entity
@Table(name = "products")
public class Product {

    // Getter và Setter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    private String name;

    @Positive(message = "Giá phải lớn hơn 0")
    private BigDecimal price;

    private String size;      // S, M, L, XL
    private String color;

    @Column(name = "stock_quantity", nullable = false)
    @Min(value = 0, message = "Số lượng không được âm")
    private Integer quantity;

    // Bắt buộc phải có constructor rỗng cho JPA
    public Product() {
    }

}

