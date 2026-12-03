package com.codegym.bds_backend.giaodich.dto;

import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Create (SRS 5.8.3) and edit (SRS 5.8.4) form, which share the same fields and messages. Messages follow the
 * SRS wording; the money is sent as text so a non-digit value gets the SRS message
 * "Số tiền chỉ được nhập số. Xin mời nhập lại" instead of a generic parse error.
 */
@Schema(description = "Thêm hoặc sửa giao dịch (SRS 5.8.3, 5.8.4)")
public record GiaoDichRequest(
        @Schema(description = "Chỉ Admin được chọn nhân viên giao dịch. Bỏ trống thì là người đang đăng nhập.",
                example = "102")
        Long nhanVienId,

        @Schema(example = "Đang thương lượng giá")
        @Size(max = 255, message = MSG_MO_TA_DAI)
        String moTa,

        @Schema(description = "Id khách hàng bên mua", example = "206")
        @NotNull(message = MSG_CHUA_NHAP_DU)
        Long khMuaId,

        @Schema(description = "Id khách hàng bên bán, phải là chủ sở hữu của BĐS", example = "203")
        @NotNull(message = MSG_CHUA_NHAP_DU)
        Long khBanId,

        @Schema(description = "Mã bất động sản", example = "BDS303")
        @NotBlank(message = MSG_CHUA_NHAP_DU)
        String maBds,

        @Schema(description = "Số tiền giao dịch (VND), chỉ gồm chữ số", example = "1800000000")
        @NotBlank(message = MSG_CHUA_NHAP_DU)
        @Pattern(regexp = "^[0-9]{1,15}$", message = MSG_SO_TIEN)
        String soTien,

        @Schema(description = "Không được sau ngày hôm nay theo giờ Việt Nam (kiểm tra trong service)",
                example = "2026-09-03")
        @NotNull(message = MSG_CHUA_NHAP_DU)
        LocalDate ngayGd,

        @Schema(description = "Tỉ lệ hoa hồng (%), từ 0 đến 100, tối đa 2 chữ số thập phân (Q05)", example = "1.5")
        @NotNull(message = MSG_CHUA_NHAP_DU)
        @DecimalMin(value = "0", message = MSG_TY_LE)
        @DecimalMax(value = "100", message = MSG_TY_LE)
        @Digits(integer = 3, fraction = 2, message = MSG_TY_LE)
        BigDecimal tyLeHoaHong,

        @Schema(description = "Bỏ trống thì là Đang xử lý (D4)", example = "DANG_XU_LY")
        TinhTrangGiaoDich tinhTrang) {

    public static final String MSG_CHUA_NHAP_DU = "Chưa nhập đủ thông tin";
    public static final String MSG_SO_TIEN = "Số tiền chỉ được nhập số. Xin mời nhập lại";
    public static final String MSG_NGAY_GD = "Ngày giao dịch không được sau ngày hôm nay";
    public static final String MSG_TY_LE = "Tỉ lệ hoa hồng phải từ 0 đến 100, tối đa 2 chữ số thập phân";
    public static final String MSG_MO_TA_DAI = "Mô tả tối đa 255 ký tự";
}
