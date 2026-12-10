package com.codegym.bds_backend.duan.dto;

import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.duan.LoaiHinhDuAn;
import com.codegym.bds_backend.duan.TinhTrangDuAn;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record DuAnRequest(
        @NotBlank(message = "Vui lòng nhập tên dự án")
        @Size(max = 150, message = "Tên dự án tối đa 150 ký tự")
        String ten,

        @NotNull(message = "Vui lòng chọn loại hình dự án")
        LoaiHinhDuAn loaiHinh,

        @Size(max = 150, message = "Tên chủ đầu tư tối đa 150 ký tự")
        String chuDauTu,

        @NotBlank(message = "Vui lòng nhập địa chỉ")
        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        String diaChi,

        @NotNull(message = "Vui lòng chọn vị trí")
        ViTri viTri,

        @DecimalMin(value = "-90", message = "Vĩ độ không hợp lệ")
        @DecimalMax(value = "90", message = "Vĩ độ không hợp lệ")
        @Digits(integer = 3, fraction = 7, message = "Vĩ độ không hợp lệ")
        BigDecimal viDo,

        @DecimalMin(value = "-180", message = "Kinh độ không hợp lệ")
        @DecimalMax(value = "180", message = "Kinh độ không hợp lệ")
        @Digits(integer = 3, fraction = 7, message = "Kinh độ không hợp lệ")
        BigDecimal kinhDo,

        @NotNull(message = "Vui lòng chọn tình trạng dự án")
        TinhTrangDuAn tinhTrang,

        @Min(value = 1900, message = "Năm bàn giao không hợp lệ")
        @Max(value = 2100, message = "Năm bàn giao không hợp lệ")
        Integer namBanGiao,

        @Positive(message = "Tổng diện tích phải lớn hơn 0")
        @Digits(integer = 8, fraction = 2, message = "Tổng diện tích không hợp lệ")
        BigDecimal tongDienTich,

        @Positive(message = "Số block phải lớn hơn 0")
        Integer soBlock,

        @Positive(message = "Số tầng phải lớn hơn 0")
        Integer soTang,

        @Positive(message = "Số căn phải lớn hơn 0")
        Integer soCan,

        @Positive(message = "Diện tích phải lớn hơn 0")
        @Digits(integer = 8, fraction = 2, message = "Diện tích không hợp lệ")
        BigDecimal dienTichTu,

        @Positive(message = "Diện tích phải lớn hơn 0")
        @Digits(integer = 8, fraction = 2, message = "Diện tích không hợp lệ")
        BigDecimal dienTichDen,

        @Size(max = 300, message = "Mô tả ngắn tối đa 300 ký tự")
        String moTaNgan,

        @Size(max = 100000, message = "Nội dung quá dài")
        String noiDung,

        Boolean noiBat,

        @Size(max = 20, message = "Tối đa 20 ảnh cho mỗi dự án")
        List<String> hinhAnh) {
}
