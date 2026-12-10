package com.codegym.bds_backend.duan.dto;

import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.duan.LoaiHinhDuAn;
import com.codegym.bds_backend.duan.TinhTrangDuAn;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record DuAnSearchRequest(
        @Schema(description = "Loại hình dự án", example = "CHUNG_CU")
        LoaiHinhDuAn loaiHinh,

        @Schema(description = "Tình trạng dự án", example = "DANG_MO_BAN")
        TinhTrangDuAn tinhTrang,

        @Schema(description = "Vị trí", example = "TRUNG_TAM")
        ViTri viTri,

        @Schema(description = "Từ khóa tìm trong mã, tên, chủ đầu tư và địa chỉ", example = "Thủ Đức")
        @Size(max = 100, message = "Từ khóa tối đa 100 ký tự")
        String tuKhoa,

        @Schema(description = "Số trang, bắt đầu từ 0", example = "0")
        @Min(value = 0, message = "Số trang không hợp lệ")
        Integer page,

        @Schema(description = "Số bản ghi mỗi trang (mặc định 10, tối đa 100)", example = "10")
        @Min(value = 1, message = "Kích thước trang không hợp lệ")
        @Max(value = 100, message = "Kích thước trang tối đa là 100")
        Integer size) {
}
