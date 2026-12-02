package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsPageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bat-dong-san")
@RequiredArgsConstructor
@Tag(name = "Lọc nhu cầu phù hợp cho bất động sản")
public class NhuCauPhuHopBdsController {
    private final NhuCauPhuHopBdsService nhuCauPhuHopBdsService;

    @GetMapping("/{id}/nhu-cau-phu-hop")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(
            summary = "Lọc danh sách nhu cầu phù hợp với một bất động sản của khách hàng",
            description = "Chỉ Admin và nhân viên được phép truy cập. Mặc định lọc nhu cầu đã duyệt "
                    + "(DA_DUYET) khác chủ sở hữu, khớp loại BĐS, vị trí, chứa diện tích BĐS "
                    + "và phù hợp khoảng giá (hoặc chưa đặt ngân sách). Admin có thể lọc thêm "
                    + "theo trạng thái; hỗ trợ tìm theo từ khóa, khoảng diện tích/giá, "
                    + "phân trang và sắp xếp.")
    public ApiResponse<NhuCauPhuHopBdsPageResponse> getNhuCauPhuHopTheoBatDongSan(
            @Parameter(description = "Id bất động sản", example = "303") @PathVariable Long id,
            @Parameter(description = "Id khách hàng sở hữu để đối chiếu (tùy chọn)", example = "203")
            @RequestParam(required = false) Long khachHangId,
            @Parameter(description = "Từ khóa tìm kiếm (mã NC, mã KH, tên khách hàng, ghi chú)")
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(required = false) LoaiBds loaiBds,
            @RequestParam(required = false) ViTri viTri,
            @RequestParam(required = false) BigDecimal dienTichTu,
            @RequestParam(required = false) BigDecimal dienTichDen,
            @RequestParam(required = false) Long giaTu,
            @RequestParam(required = false) Long giaDen,
            @RequestParam(required = false) TrangThaiNhuCau trangThai,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal JwtPrincipal principal) {
        Long taiKhoanId = principal != null ? principal.userId() : null;
        NhuCauPhuHopBdsFilter filter = new NhuCauPhuHopBdsFilter(
                khachHangId, tuKhoa, loaiBds, viTri, dienTichTu, dienTichDen, giaTu, giaDen, trangThai);
        return ApiResponse.ok(nhuCauPhuHopBdsService.findNhuCauPhuHop(taiKhoanId, id, filter, page, size, sort));
    }
}
