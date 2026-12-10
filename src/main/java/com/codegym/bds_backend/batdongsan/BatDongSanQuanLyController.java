package com.codegym.bds_backend.batdongsan;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanDetailResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLyItemResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLySearchRequest;
import com.codegym.bds_backend.batdongsan.dto.GanDuAnRequest;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bat-dong-san")
@RequiredArgsConstructor
@Tag(name = "Quản lý bất động sản",
        description = "Xem danh sách bất động sản cho Admin, nhân viên và xóa bất động sản (SRS 5.6.1)")
public class BatDongSanQuanLyController {

    private final BatDongSanQuanLyService batDongSanQuanLyService;

    @GetMapping("/quan-ly")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(
            summary = "Xem danh sách bất động sản (Admin và nhân viên)",
            description = "Lọc theo mã bất động sản, mã khách hàng, tình trạng (0, 1 hoặc 2 giá trị CO_SAN/DA_BAN), "
                    + "loại, vị trí, hướng, khoảng diện tích, khoảng giá (VND); "
                    + "phân trang mặc định 10 bản ghi/trang và sắp xếp mới nhất trước. "
                    + "Chỉ Admin và nhân viên được phép truy cập.")
    public ApiResponse<PageResponse<BatDongSanQuanLyItemResponse>> getDanhSachBatDongSanQuanLy(
            @AuthenticationPrincipal JwtPrincipal principal,
            @Valid @ParameterObject BatDongSanQuanLySearchRequest request) {
        Long taiKhoanId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(
                batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(taiKhoanId, request),
                "Lấy danh sách bất động sản thành công");
    }

    @PutMapping("/{id}/du-an")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Gắn hoặc gỡ bất động sản khỏi dự án (Chỉ Admin)",
            description = "duAnId là id dự án chưa xóa; gửi null để gỡ. Trả chi tiết bất động sản sau khi cập nhật.")
    public ApiResponse<BatDongSanDetailResponse> updateDuAnCuaBatDongSan(
            @AuthenticationPrincipal JwtPrincipal principal,
            @Parameter(description = "Id bất động sản", example = "308") @PathVariable Long id,
            @Valid @RequestBody GanDuAnRequest request) {
        Long taiKhoanId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(
                batDongSanQuanLyService.updateDuAnCuaBatDongSan(taiKhoanId, id, request.duAnId()),
                "Cập nhật dự án của bất động sản thành công");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Xóa mềm bất động sản (Chỉ Admin)",
            description = "Chỉ Admin được phép xóa mềm bất động sản. Từ chối nếu bất động sản đã bán "
                    + "hoặc đang có giao dịch/lịch sử giao dịch.")
    public ApiResponse<Void> deleteBatDongSan(
            @AuthenticationPrincipal JwtPrincipal principal,
            @Parameter(description = "Id bất động sản", example = "304") @PathVariable Long id) {
        Long taiKhoanId = principal != null ? principal.userId() : null;
        batDongSanQuanLyService.deleteBatDongSan(taiKhoanId, id);
        return ApiResponse.ok(null, "Xóa bất động sản thành công");
    }
}
