package com.codegym.bds_backend.thongke;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.thongke.dto.GiaoDichThongKePageResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/thong-ke")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Thống kê")
public class ThongKeController {
    private final ThongKeService thongKeService;

    @GetMapping
    @Operation(
            summary = "Xem thống kê giao dịch thành công và thu nhập theo năm hoặc tháng",
            description = "Chỉ Admin. Nếu không truyền nam sẽ lấy năm hiện tại (Asia/Ho_Chi_Minh). "
                    + "Nếu không truyền thang sẽ thống kê cả năm. Biểu đồ luôn trả đủ 12 tháng của năm đã chọn. "
                    + "Mọi giá trị tiền tệ trả về theo đơn vị gốc VNĐ.")
    public ApiResponse<ThongKeResponse> getThongKe(
            @RequestParam(required = false) Integer nam,
            @RequestParam(required = false) Integer thang,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        Long taiKhoanId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(thongKeService.getThongKe(taiKhoanId, nam, thang, page, size));
    }

    @GetMapping("/giao-dich")
    @Operation(
            summary = "Xem phân trang bảng chi tiết giao dịch thành công trong kỳ thống kê",
            description = "Chỉ Admin. Dùng khi chuyển trang bảng chi tiết giao dịch thành công theo năm hoặc tháng. "
                    + "Sắp xếp giao dịch mới nhất trước. Giá trị tiền tệ tính theo đơn vị gốc VNĐ.")
    public ApiResponse<GiaoDichThongKePageResponse> getChiTietGiaoDich(
            @RequestParam(required = false) Integer nam,
            @RequestParam(required = false) Integer thang,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        Long taiKhoanId = principal != null ? principal.userId() : null;
        return ApiResponse.ok(thongKeService.getChiTietGiaoDich(taiKhoanId, nam, thang, page, size));
    }
}
