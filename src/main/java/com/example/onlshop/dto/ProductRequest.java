package com.example.onlshop.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(
        @NotNull(message = "Danh mục không được để trống")
        Long categoryId,

        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 200, message = "Tên sản phẩm tối đa 200 ký tự")
        String name,

        @NotBlank(message = "Slug không được để trống")
        @Size(max = 220, message = "Slug tối đa 220 ký tự")
        String slug,

        String description,

        @NotNull(message = "Giá không được để trống")
        @DecimalMin(value = "0.01", message = "Giá phải lớn hơn 0")
        BigDecimal price,

        @NotNull(message = "Số lượng tồn kho không được để trống")
        @Min(value = 0, message = "Số lượng tồn kho không được âm")
        Integer quantity,

        @Size(max = 20, message = "Size tối đa 20 ký tự")
        String size,

        @Size(max = 50, message = "Màu sắc tối đa 50 ký tự")
        String color,

        @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
        String imageUrl
) {
}
