package com.codegym.bds_backend.batdongsan.dto;

import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Set;

public record BatDongSanQuanLySearchRequest(
        @Schema(description = "Mã bất động sản (tìm gần đúng, không phân biệt hoa/thường)", example = "BDS301")
        @Size(max = 50, message = "Mã bất động sản tối đa 50 ký tự")
        String maBds,

        @Schema(description = "Mã khách hàng chủ sở hữu (tìm gần đúng, không phân biệt hoa/thường)",
                example = "KH201")
        @Size(max = 50, message = "Mã khách hàng tối đa 50 ký tự")
        String maKh,

        @Schema(description = "Danh sách tình trạng cần lọc (0, 1 hoặc 2 giá trị: CO_SAN, DA_BAN)",
                example = "[\"CO_SAN\"]")
        Set<TinhTrangBds> tinhTrang,

        @Schema(description = "Loại BĐS", example = "DAT")
        LoaiBds loaiBds,

        @Schema(description = "Vị trí", example = "TRUNG_TAM")
        ViTri viTri,

        @Schema(description = "Hướng", example = "DONG")
        Huong huong,

        @Schema(description = "Diện tích từ (m²)", example = "100")
        @PositiveOrZero(message = "Diện tích không hợp lệ")
        BigDecimal dienTichTu,

        @Schema(description = "Diện tích đến (m²)", example = "150")
        @PositiveOrZero(message = "Diện tích không hợp lệ")
        BigDecimal dienTichDen,

        @Schema(description = "Giá từ (VND)", example = "1000000000")
        @PositiveOrZero(message = "Giá tiền không hợp lệ")
        BigDecimal giaTu,

        @Schema(description = "Giá đến (VND)", example = "5000000000")
        @PositiveOrZero(message = "Giá tiền không hợp lệ")
        BigDecimal giaDen,

        @Schema(description = "Số trang, bắt đầu từ 0", example = "0")
        @Min(value = 0, message = "Số trang phải lớn hơn hoặc bằng 0")
        Integer page,

        @Schema(description = "Số bản ghi mỗi trang (mặc định 10, tối đa 100)", example = "10")
        @Min(value = 1, message = "Kích thước trang phải từ 1 đến 100")
        Integer size,

        @Schema(description = "Sắp xếp: ngayDang | id | maBds | tinhTrang, kèm asc hoặc desc",
                example = "ngayDang,desc")
        String sort) {
}
