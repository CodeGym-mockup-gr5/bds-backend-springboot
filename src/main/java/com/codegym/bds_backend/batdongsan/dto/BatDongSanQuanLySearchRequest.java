package com.codegym.bds_backend.batdongsan.dto;

import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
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
