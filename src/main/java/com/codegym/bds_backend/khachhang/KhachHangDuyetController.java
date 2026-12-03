package com.codegym.bds_backend.khachhang;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.DuyetKhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangChoDuyetResponse;
import com.codegym.bds_backend.khachhang.dto.TuChoiKhachHangRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/khach-hang")
@RequiredArgsConstructor
@Tag(name = "Duyệt khách hàng đăng tin bán")
public class KhachHangDuyetController {

    private final KhachHangDuyetService khachHangDuyetService;

    @GetMapping("/cho-duyet")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Xem danh sách khách hàng chờ duyệt đăng tin bán",
            description = "Chỉ Admin. Sắp xếp theo id tăng dần (chờ lâu nhất lên đầu), tham số sort bị bỏ qua.")
    public ApiResponse<PageResponse<KhachHangChoDuyetResponse>> getDanhSachKhachHangChoDuyet(
            @ParameterObject Pageable pageable,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(
                khachHangDuyetService.getDanhSachKhachHangChoDuyet(pageable, principal),
                "Lấy danh sách khách hàng chờ duyệt thành công");
    }

    @PutMapping("/{id}/duyet")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Duyệt đăng tin bán cho khách hàng",
            description = "Chỉ Admin. Chuyển khách từ CHO_DUYET sang DA_DUYET và xóa lý do từ chối cũ. "
                    + "Trả 404 nếu không tìm thấy khách, 409 nếu khách không ở trạng thái chờ duyệt.")
    public ApiResponse<DuyetKhachHangResponse> approveKhachHang(
            @PathVariable Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(khachHangDuyetService.approveKhachHang(id, principal), "Duyệt khách hàng thành công");
    }

    @PutMapping("/{id}/tu-choi")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Từ chối yêu cầu đăng tin bán của khách hàng",
            description = "Chỉ Admin. Chuyển khách từ CHO_DUYET sang TU_CHOI và lưu lý do (tối đa 255 ký tự). "
                    + "Khách được sửa CCCD, email, số điện thoại rồi gửi lại yêu cầu. "
                    + "Trả 404 nếu không tìm thấy khách, 409 nếu khách không ở trạng thái chờ duyệt.")
    public ApiResponse<DuyetKhachHangResponse> rejectKhachHang(
            @PathVariable Long id,
            @Valid @RequestBody TuChoiKhachHangRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(khachHangDuyetService.rejectKhachHang(id, request.lyDo(), principal),
                "Từ chối khách hàng thành công");
    }
}
