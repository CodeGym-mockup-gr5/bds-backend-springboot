package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsPageResponse;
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
@RequestMapping("/api/v1/bat-dong-san")
@RequiredArgsConstructor
@Tag(name = "Lọc nhu cầu phù hợp cho bất động sản")
public class NhuCauPhuHopBdsController {
    private final NhuCauPhuHopBdsService nhuCauPhuHopBdsService;

    @GetMapping("/{id}/nhu-cau-phu-hop")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(
            summary = "Lọc danh sách nhu cầu phù hợp với một bất động sản của khách hàng",
            description = "Chỉ Admin và nhân viên được phép truy cập. Lọc sơ bộ nhu cầu DA_DUYET "
                    + "khác chủ sở hữu, cùng loại BĐS, diện tích trong khoảng [dienTichMin*0.8, "
                    + "dienTichMax*1.2] và giá <= giaMax*1.15 (nếu có ngân sách); chấm điểm đồng bộ "
                    + "với ChamDiemGoiY (>= 60 điểm), sắp xếp điểm giảm dần và phân trang. Trả 404 "
                    + "nếu không tìm thấy BĐS/chủ sở hữu, 409 nếu BĐS đã bán.")
    public ApiResponse<NhuCauPhuHopBdsPageResponse> getNhuCauPhuHopTheoBatDongSan(
            @Parameter(description = "Id bất động sản", example = "303") @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort,
            @AuthenticationPrincipal JwtPrincipal principal) {
        Long taiKhoanId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(nhuCauPhuHopBdsService.findNhuCauPhuHop(taiKhoanId, id, page, size, sort));
    }
}
