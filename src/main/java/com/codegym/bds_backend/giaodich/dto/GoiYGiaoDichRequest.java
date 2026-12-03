package com.codegym.bds_backend.giaodich.dto;

import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Schema(description = "Lọc gợi ý giao dịch (SRS 5.8.5). Mọi tham số đều không bắt buộc.")
public record GoiYGiaoDichRequest(
        @Schema(description = "Loại BĐS", example = "NHA_O")
        LoaiBds loaiBds,

        @Schema(description = "Vị trí của BĐS", example = "TRUNG_TAM")
        ViTri viTri,

        @Schema(description = "Điểm tối thiểu, từ 60 (mặc định, bằng ngưỡng của bộ chấm điểm) đến 100",
                example = "80")
        @Min(value = 60, message = MSG_DIEM)
        @Max(value = 100, message = MSG_DIEM)
        Integer diemToiThieu,

        @Schema(description = "Trang, bắt đầu từ 0", example = "0")
        @Min(value = 0, message = "Số trang không hợp lệ")
        Integer page,

        @Schema(description = "Số dòng mỗi trang, mặc định 10", example = "10")
        @Min(value = 1, message = "Số dòng mỗi trang phải từ 1 đến 100")
        @Max(value = 100, message = "Số dòng mỗi trang phải từ 1 đến 100")
        Integer size) {

    public static final String MSG_DIEM = "Điểm tối thiểu phải từ 60 đến 100";
}
