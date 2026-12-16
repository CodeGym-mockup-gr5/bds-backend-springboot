package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauResponse;
import com.codegym.bds_backend.nhucau.dto.ThongKeTrangThaiNhuCauResponse;
import com.codegym.bds_backend.nhucau.dto.TuChoiNhuCauRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/nhu-cau")
@RequiredArgsConstructor
@Tag(name = "Quản lý và duyệt nhu cầu")
public class NhuCauController {
    private final NhuCauService nhuCauService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(summary = "Xem danh sách nhu cầu, mới nhất trước",
            description = "Admin xem mọi trạng thái và lọc được theo trangThai. Nhân viên chỉ nhận nhu cầu "
                    + "DA_DUYET, tham số trangThai bị bỏ qua. dienTich: nhu cầu có khoảng diện tích chứa giá trị "
                    + "này. q: tìm theo mã NC hoặc mã KH, không phân biệt hoa thường.")
    public ApiResponse<PageResponse<NhuCauResponse>> findNhuCau(
            @RequestParam(required = false) TrangThaiNhuCau trangThai,
            @RequestParam(required = false) LoaiBds loaiBds,
            @RequestParam(required = false) ViTri viTri,
            @RequestParam(required = false) BigDecimal dienTich,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        NhuCauFilter filter = new NhuCauFilter(trangThai, loaiBds, viTri, dienTich, q);
        return ApiResponse.ok(nhuCauService.findNhuCau(principal.userId(), filter, page, size));
    }

    @GetMapping("/thong-ke-trang-thai")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Đếm số nhu cầu theo trạng thái", description = "Chỉ Admin. Dùng cho các chip lọc.")
    public ApiResponse<ThongKeTrangThaiNhuCauResponse> countNhuCauTheoTrangThai() {
        return ApiResponse.ok(nhuCauService.countNhuCauTheoTrangThai());
    }

    @PutMapping("/{id}/duyet")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(summary = "Duyệt nhu cầu chờ duyệt còn tồn đọng",
            description = "Admin hoặc nhân viên. Nhu cầu mới không còn qua bước duyệt, endpoint này chỉ để xử lý "
                    + "các nhu cầu CHO_DUYET cũ: chuyển sang DA_DUYET. Trả 404 nếu không tìm thấy, "
                    + "409 nếu nhu cầu không ở trạng thái chờ duyệt.")
    public ApiResponse<NhuCauResponse> approveNhuCau(
            @PathVariable Long id, @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(nhuCauService.approveNhuCau(id, principal.userId()), "Duyệt nhu cầu thành công");
    }

    @PutMapping("/{id}/tu-choi")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(summary = "Từ chối nhu cầu (hậu kiểm)",
            description = "Admin hoặc nhân viên. Chuyển nhu cầu CHO_DUYET hoặc DA_DUYET sang TU_CHOI và lưu lý do "
                    + "(tối đa 255 ký tự). Trả 404 nếu không tìm thấy, 409 nếu nhu cầu đã bị từ chối.")
    public ApiResponse<NhuCauResponse> rejectNhuCau(
            @PathVariable Long id,
            @Valid @RequestBody TuChoiNhuCauRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(
                nhuCauService.rejectNhuCau(id, request.lyDo(), principal.userId()), "Từ chối nhu cầu thành công");
    }
}
