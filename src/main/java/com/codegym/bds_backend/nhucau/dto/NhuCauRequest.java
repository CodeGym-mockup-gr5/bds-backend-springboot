package com.codegym.bds_backend.nhucau.dto;

import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@KhoangNhuCauHopLe
public record NhuCauRequest(
        @NotNull(message = "Vui lòng chọn loại bất động sản")
        LoaiBds loaiBds,

        @NotNull(message = "Vui lòng chọn vị trí")
        ViTri viTri,

        @NotNull(message = "Vui lòng nhập diện tích tối thiểu")
        @Positive(message = "Diện tích tối thiểu phải lớn hơn 0")
        @Digits(integer = 8, fraction = 2,
                message = "Diện tích tối thiểu không quá 99.999.999 m² và tối đa 2 chữ số thập phân")
        BigDecimal dienTichMin,

        @NotNull(message = "Vui lòng nhập diện tích tối đa")
        @Positive(message = "Diện tích tối đa phải lớn hơn 0")
        @Digits(integer = 8, fraction = 2,
                message = "Diện tích tối đa không quá 99.999.999 m² và tối đa 2 chữ số thập phân")
        BigDecimal dienTichMax,

        @NotNull(message = "Vui lòng nhập giá tối thiểu")
        @Positive(message = "Giá tối thiểu phải lớn hơn 0")
        @Max(value = 999_999_999_999_999L, message = "Giá tối thiểu không quá 15 chữ số")
        Long giaMin,

        @NotNull(message = "Vui lòng nhập giá tối đa")
        @Positive(message = "Giá tối đa phải lớn hơn 0")
        @Max(value = 999_999_999_999_999L, message = "Giá tối đa không quá 15 chữ số")
        Long giaMax,

        @Size(max = 50, message = "Ghi chú tối đa 50 ký tự")
        String ghiChu) {

    public NhuCauRequest {
        ghiChu = (ghiChu == null || ghiChu.isBlank()) ? null : ghiChu.trim();
    }
}
