package com.codegym.bds_backend.giaodich.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record GiaoDichSearchRequest(
        @Schema(description = "Từ khóa tìm trong mã GD, mã hoặc tên nhân viên, mã hoặc tên bên mua, bên bán "
                + "và mã BĐS", example = "GD505")
        @Size(max = 100, message = "Từ khóa tối đa 100 ký tự")
        String tuKhoa,

        @Schema(description = "Số trang, bắt đầu từ 0", example = "0")
        @Min(value = 0, message = "Số trang không hợp lệ")
        Integer page,

        @Schema(description = "Số dòng mỗi trang (mặc định 10, tối đa 100)", example = "10")
        @Min(value = 1, message = "Kích thước trang không hợp lệ")
        @Max(value = 100, message = "Kích thước trang tối đa là 100")
        Integer size) {
}
