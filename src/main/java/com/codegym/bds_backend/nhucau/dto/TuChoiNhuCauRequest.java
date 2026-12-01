package com.codegym.bds_backend.nhucau.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TuChoiNhuCauRequest(
        @NotBlank(message = "Vui lòng nhập lý do từ chối")
        @Size(max = 255, message = "Lý do từ chối tối đa 255 ký tự")
        String lyDo) {

    public TuChoiNhuCauRequest {
        lyDo = lyDo == null ? null : lyDo.trim();
    }
}
