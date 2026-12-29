package com.example.onlshop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PlaceOrderRequest(
        @NotBlank(message = "Tên người nhận không được để trống")
        @Size(max = 100)
        String receiverName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0")
        @Size(max = 20)
        String receiverPhone,

        @NotBlank(message = "Địa chỉ giao hàng không được để trống")
        @Size(max = 255)
        String shippingAddress,

        String note
) {
}
