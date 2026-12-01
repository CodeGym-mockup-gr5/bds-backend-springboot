package com.codegym.bds_backend.batdongsan;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanKhachHangPageResponse;
import com.codegym.bds_backend.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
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
@Tag(name = "Bất động sản của khách hàng")
public class BatDongSanKhachHangController {
    private final BatDongSanKhachHangService batDongSanKhachHangService;

    @GetMapping("/{id}/bat-dong-san")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(
            summary = "Xem danh sách bất động sản của một khách hàng, mới nhất trước",
            description = "Chỉ Admin và nhân viên được phép truy cập. Hỗ trợ lọc theo tình trạng "
                    + "(CO_SAN, DA_BAN), tìm kiếm theo tuKhoa (mã BĐS hoặc địa chỉ trong phạm vi "
                    + "khách hàng đó), phân trang và sắp xếp.")
    public ApiResponse<BatDongSanKhachHangPageResponse> getBatDongSanCuaKhachHang(
            @Parameter(description = "Id khách hàng", example = "201") @PathVariable Long id,
            @RequestParam(required = false) TinhTrangBds tinhTrang,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal JwtPrincipal principal) {
        Long taiKhoanId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(batDongSanKhachHangService.findBatDongSanCuaKhachHang(
                taiKhoanId, id, tinhTrang, tuKhoa, page, size, sort));
    }
}
