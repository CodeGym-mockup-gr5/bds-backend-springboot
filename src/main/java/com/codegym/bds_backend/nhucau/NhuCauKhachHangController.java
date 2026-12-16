package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/khach-hang")
@RequiredArgsConstructor
@Tag(name = "Nhu cầu của khách hàng")
public class NhuCauKhachHangController {
    private final NhuCauKhachHangService nhuCauKhachHangService;

    @GetMapping("/{id}/nhu-cau")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN', 'KHACH_HANG')")
    @Operation(summary = "Xem danh sách nhu cầu của một khách hàng, mới nhất trước. "
            + "Nhân viên và Admin xem mọi khách, khách hàng chỉ xem của chính mình. "
            + "Nhân viên chỉ nhận nhu cầu DA_DUYET, Admin và chính khách hàng nhận mọi trạng thái. "
            + "dienTich: chỉ lấy nhu cầu có khoảng diện tích chứa giá trị này")
    public ApiResponse<PageResponse<NhuCauKhachHangResponse>> findNhuCauCuaKhachHang(
            @PathVariable Long id,
            @RequestParam(required = false) LoaiBds loaiBds,
            @RequestParam(required = false) ViTri viTri,
            @RequestParam(required = false) BigDecimal dienTich,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        NhuCauKhachHangFilter filter = new NhuCauKhachHangFilter(loaiBds, viTri, dienTich);
        return ApiResponse.ok(
                nhuCauKhachHangService.findNhuCauCuaKhachHang(principal.userId(), id, filter, page, size));
    }

    @GetMapping("/me/nhu-cau")
    @PreAuthorize("hasRole('KHACH_HANG')")
    @Operation(summary = "Khách hàng xem danh sách nhu cầu của chính mình (lịch sử đăng bài), mới nhất trước")
    public ApiResponse<PageResponse<NhuCauKhachHangResponse>> findNhuCauCuaToi(
            @RequestParam(required = false) LoaiBds loaiBds,
            @RequestParam(required = false) ViTri viTri,
            @RequestParam(required = false) BigDecimal dienTich,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        NhuCauKhachHangFilter filter = new NhuCauKhachHangFilter(loaiBds, viTri, dienTich);
        return ApiResponse.ok(nhuCauKhachHangService.findNhuCauCuaToi(principal.userId(), filter, page, size));
    }

    @PostMapping("/me/nhu-cau")
    @PreAuthorize("hasRole('KHACH_HANG')")
    @Operation(summary = "Khách hàng thêm nhu cầu cho chính mình",
            description = "Nhu cầu mới ở trạng thái DA_DUYET, hiển thị ngay và được hậu kiểm. Mã NC sinh tự động. "
                    + "Trả 400 nếu đã có 5 nhu cầu đang hoạt động, đã tạo 3 nhu cầu trong ngày "
                    + "(tính cả nhu cầu đã xóa) hoặc trùng hệt một nhu cầu chưa bị từ chối.")
    public ResponseEntity<ApiResponse<NhuCauKhachHangResponse>> createNhuCauCuaToi(
            @Valid @RequestBody NhuCauRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        NhuCauKhachHangResponse nhuCau = nhuCauKhachHangService.createNhuCauCuaToi(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(nhuCau, "Thêm nhu cầu thành công"));
    }

    @PostMapping("/{id}/nhu-cau")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(summary = "Nhân viên hoặc Admin thêm nhu cầu cho khách hàng",
            description = "Nhu cầu mới ở trạng thái DA_DUYET. Trả 404 nếu không tìm thấy khách hàng.")
    public ResponseEntity<ApiResponse<NhuCauKhachHangResponse>> createNhuCauChoKhachHang(
            @PathVariable Long id,
            @Valid @RequestBody NhuCauRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        NhuCauKhachHangResponse nhuCau =
                nhuCauKhachHangService.createNhuCauChoKhachHang(principal.userId(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(nhuCau, "Thêm nhu cầu thành công"));
    }

    @PutMapping("/me/nhu-cau/{nhuCauId}")
    @PreAuthorize("hasRole('KHACH_HANG')")
    @Operation(summary = "Khách hàng sửa và gửi lại nhu cầu bị từ chối",
            description = "Chỉ sửa được nhu cầu TU_CHOI của chính mình. Sau khi gửi lại, nhu cầu chuyển DA_DUYET và "
                    + "xóa lý do từ chối. Trả 400 nếu trùng hệt nhu cầu khác chưa bị từ chối, "
                    + "404 nếu không tìm thấy, 403 nếu là nhu cầu của khách khác, "
                    + "409 nếu nhu cầu không ở trạng thái bị từ chối.")
    public ApiResponse<NhuCauKhachHangResponse> resubmitNhuCau(
            @PathVariable Long nhuCauId,
            @Valid @RequestBody NhuCauRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(nhuCauKhachHangService.resubmitNhuCau(principal.userId(), nhuCauId, request),
                "Gửi lại nhu cầu thành công");
    }

    @DeleteMapping("/me/nhu-cau/{nhuCauId}")
    @PreAuthorize("hasRole('KHACH_HANG')")
    @Operation(summary = "Khách hàng xóa nhu cầu của chính mình",
            description = "Xóa mềm nhu cầu ở mọi trạng thái (CHO_DUYET, DA_DUYET, TU_CHOI). "
                    + "Không thay đổi trạng thái là khách mua của khách hàng. "
                    + "Trả 404 nếu không tìm thấy, 403 nếu là nhu cầu của khách khác.")
    public ApiResponse<Void> deleteNhuCau(
            @PathVariable Long nhuCauId,
            @AuthenticationPrincipal JwtPrincipal principal) {
        nhuCauKhachHangService.deleteNhuCau(principal.userId(), nhuCauId);
        return ApiResponse.ok(null, "Xóa nhu cầu thành công");
    }
}
