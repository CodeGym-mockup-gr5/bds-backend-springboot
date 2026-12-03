package com.codegym.bds_backend.bieumau.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

public record BieuMauRequest(
        @NotBlank(message = "Chưa nhập đủ thông tin cần thiết")
        @Size(max = 255, message = "Tên biểu mẫu không được vượt quá 255 ký tự")
        String tenBieuMau,

        @Size(max = 5000, message = "Nội dung không được vượt quá 5000 ký tự")
        String noiDung,

        MultipartFile tep
) {
}
