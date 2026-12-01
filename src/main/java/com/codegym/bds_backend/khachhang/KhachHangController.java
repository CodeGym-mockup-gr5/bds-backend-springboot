package com.codegym.bds_backend.khachhang;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangListItemResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.LoaiKhachHang;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/khach-hang")
@RequiredArgsConstructor
@Tag(name = "Khách hàng")
public class KhachHangController {

    private final KhachHangService khachHangService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(summary = "Xem danh sách khách hàng có tìm kiếm, lọc loại khách và phân trang",
            description = "Admin và Nhân viên truy cập được. Số điện thoại chỉ trả về cho Admin (D14).")
    public ApiResponse<PageResponse<KhachHangListItemResponse>> getDanhSachKhachHang(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) LoaiKhachHang loaiKh,
            @ParameterObject
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(
                khachHangService.findDanhSachKhachHang(keyword, loaiKh, pageable, principal),
                "Lấy danh sách khách hàng thành công");
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(summary = "Xem thông tin chi tiết một khách hàng",
            description = "Admin và Nhân viên truy cập được. Số điện thoại chỉ trả về cho Admin (D14).")
    public ApiResponse<KhachHangResponse> getChiTietKhachHang(
            @PathVariable Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(
                khachHangService.findKhachHangById(id, principal),
                "Lấy thông tin chi tiết khách hàng thành công");
    }
}
