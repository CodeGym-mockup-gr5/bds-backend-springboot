package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.goiy.dto.GoiYBatDongSanResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/nhu-cau")
@RequiredArgsConstructor
@Tag(name = "Gợi ý bất động sản cho nhu cầu")
public class GoiYBatDongSanController {
    private final GoiYBatDongSanService goiYBatDongSanService;

    @GetMapping("/{id}/goi-y")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN', 'KHACH_HANG')")
    @Operation(summary = "Gợi ý bất động sản phù hợp với nhu cầu",
            description = "Chấm điểm theo giá (40), diện tích (35), vị trí (25); nhu cầu không có giá thì tiêu chí "
                    + "giá được 30/40. Điểm phù hợp bằng tổng điểm các lý do. Chỉ lấy BĐS CO_SAN cùng loại, "
                    + "không thuộc khách của nhu cầu, điểm từ 60 trở lên. Sắp theo điểm giảm dần, "
                    + "rồi ngày đăng mới hơn, tối đa 10 BĐS. "
                    + "Khách hàng chỉ xem được nhu cầu của mình (403). Trả 404 nếu không tìm thấy nhu cầu, "
                    + "409 nếu nhu cầu chưa được duyệt.")
    public ApiResponse<List<GoiYBatDongSanResponse>> findGoiYBatDongSan(
            @PathVariable Long id, @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(goiYBatDongSanService.findGoiYBatDongSan(principal.userId(), id));
    }
}
