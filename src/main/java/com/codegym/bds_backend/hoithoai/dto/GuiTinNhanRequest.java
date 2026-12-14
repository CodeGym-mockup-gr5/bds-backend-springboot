package com.codegym.bds_backend.hoithoai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GuiTinNhanRequest(
        @NotBlank(message = "Vui lòng nhập nội dung tin nhắn")
        @Size(max = 1000, message = "Nội dung tin nhắn không được vượt quá 1000 ký tự")
        String noiDung) {
}
