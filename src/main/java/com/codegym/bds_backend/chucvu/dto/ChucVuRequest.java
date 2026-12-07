package com.codegym.bds_backend.chucvu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChucVuRequest(
        @NotBlank(message = "Vui lòng nhập tên chức vụ")
        @Size(max = 50, message = "Tên chức vụ tối đa 50 ký tự")
        String ten) {
}
