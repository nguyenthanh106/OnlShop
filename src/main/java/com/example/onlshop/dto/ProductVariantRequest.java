package com.example.onlshop.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductVariantRequest(
        @NotBlank(message = "SKU không được để trống")
        @Size(max = 60, message = "SKU tối đa 60 ký tự")
        String sku,

        @Size(max = 20, message = "Size tối đa 20 ký tự")
        String size,

        @Size(max = 50, message = "Màu sắc tối đa 50 ký tự")
        String color,

        @NotNull(message = "Giá không được để trống")
        @DecimalMin(value = "0.01", message = "Giá phải lớn hơn 0")
        BigDecimal price,

        @NotNull(message = "Tồn kho không được để trống")
        @Min(value = 0, message = "Tồn kho không được âm")
        Integer quantity,

        @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
        String imageUrl
) {
}
