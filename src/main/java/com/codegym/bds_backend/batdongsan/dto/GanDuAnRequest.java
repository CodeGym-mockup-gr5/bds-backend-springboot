package com.codegym.bds_backend.batdongsan.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;

public record GanDuAnRequest(
        @Schema(description = "Id dự án, null để gỡ BĐS khỏi dự án", example = "1")
        @Positive(message = "Dự án không hợp lệ")
        Long duAnId) {
}
