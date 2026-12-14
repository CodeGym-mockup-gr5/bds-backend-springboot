package com.codegym.bds_backend.hoithoai.dto;

import jakarta.validation.constraints.NotNull;

public record TaoHoiThoaiRequest(
        @NotNull(message = "Vui lòng chọn bất động sản cần tư vấn")
        Long batDongSanId) {
}
