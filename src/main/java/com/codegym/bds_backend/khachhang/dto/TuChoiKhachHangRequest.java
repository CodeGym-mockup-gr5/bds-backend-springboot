package com.codegym.bds_backend.khachhang.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Lý do Admin từ chối yêu cầu đăng tin bán của khách hàng")
public record TuChoiKhachHangRequest(
        @Schema(description = "Lý do từ chối, tối đa 255 ký tự", example = "Số CCCD không khớp với giấy tờ")
        @NotBlank(message = "Vui lòng nhập lý do từ chối")
        @Size(max = 255, message = "Lý do từ chối tối đa 255 ký tự")
        String lyDo) {

    public TuChoiKhachHangRequest {
        lyDo = lyDo == null ? null : lyDo.trim();
    }
}
