package com.codegym.bds_backend.thongbao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record UpdateThongBaoRequest(
        @NotNull(message = "Chưa nhập đủ thông tin cần thiết")
        LocalDate ngay,

        @NotBlank(message = "Chưa nhập đủ thông tin cần thiết")
        @Size(max = 255, message = "Tên thông báo tối đa 255 ký tự")
        String tenThongBao,

        @NotBlank(message = "Chưa nhập đủ thông tin cần thiết")
        @Size(max = 50000, message = "Nội dung thông báo tối đa 50000 ký tự")
        String noiDung
) {
}
