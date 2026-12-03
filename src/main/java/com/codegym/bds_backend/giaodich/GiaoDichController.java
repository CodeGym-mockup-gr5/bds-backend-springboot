package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichDetailResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichRequest;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import com.codegym.bds_backend.giaodich.dto.GoiYGiaoDichRequest;
import com.codegym.bds_backend.giaodich.dto.GoiYGiaoDichResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Giao dịch", description = "Quản lý giao dịch (SRS 5.8)")
@RestController
@RequestMapping("/api/v1/giao-dich")
@RequiredArgsConstructor
public class GiaoDichController {

    static final String MSG_XOA_THANH_CONG = "Xóa thành công";
    static final String MSG_THEM_THANH_CONG = "Thêm giao dịch thành công";
    static final String MSG_SUA_THANH_CONG = "Cập nhật giao dịch thành công";

    private final GiaoDichService giaoDichService;
    private final GoiYGiaoDichService goiYGiaoDichService;

    @Operation(
            summary = "Xem danh sách giao dịch",
            description = "SRS 5.8.1. Chỉ Admin và nhân viên. Tìm theo từ khóa trong mã GD, mã hoặc tên nhân viên, "
                    + "mã hoặc tên bên mua, bên bán và mã BĐS. Mới nhất trước theo ngày giao dịch, "
                    + "mặc định 10 dòng mỗi trang. Mỗi dòng có cờ coTheXoa theo quyền của người đang đăng nhập.")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    public ApiResponse<PageResponse<GiaoDichListItemResponse>> searchGiaoDich(
            @Valid @ParameterObject GiaoDichSearchRequest request) {
        return ApiResponse.ok(giaoDichService.searchGiaoDich(request));
    }

    @Operation(
            summary = "Gợi ý giao dịch",
            description = "SRS 5.8.5. Danh sách cặp nhu cầu mua và BĐS trên toàn hệ thống, dùng lại bộ chấm điểm "
                    + "S2-23 (ChamDiemGoiY). Chỉ nhu cầu Đã duyệt, BĐS Có sẵn cùng loại, không thuộc khách của "
                    + "nhu cầu. Bỏ cặp mà bên mua đã có giao dịch Đang xử lý hoặc Thành công với BĐS đó. "
                    + "Điểm giảm dần, mặc định 10 dòng mỗi trang. Lọc tùy chọn: loaiBds, viTri (của BĐS), "
                    + "diemToiThieu (60 đến 100).")
    @GetMapping("/goi-y")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    public ApiResponse<PageResponse<GoiYGiaoDichResponse>> findGoiYGiaoDich(
            @Valid @ParameterObject GoiYGiaoDichRequest request) {
        return ApiResponse.ok(goiYGiaoDichService.findGoiYGiaoDich(request));
    }

    @Operation(
            summary = "Xem chi tiết giao dịch",
            description = "SRS 5.8.2. Chỉ Admin và nhân viên còn hiệu lực trong DB. Trả về thông tin giao dịch, "
                    + "bất động sản và hai cờ coTheSua, coTheXoa theo quyền của người đang đăng nhập.")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    public ApiResponse<GiaoDichDetailResponse> getGiaoDich(@PathVariable Long id) {
        return ApiResponse.ok(giaoDichService.getGiaoDich(id));
    }

    @Operation(
            summary = "Thêm giao dịch",
            description = "SRS 5.8.3. Nhân viên tạo giao dịch cho chính mình, Admin được chọn nhân viên. "
                    + "Bên bán phải là chủ sở hữu BĐS, bên mua phải là khách mua đã duyệt và khác bên bán. "
                    + "BĐS đã bán không tạo được giao dịch mới. Tạo ở trạng thái Thành công thì BĐS chuyển "
                    + "sang Đã bán và các giao dịch Đang xử lý khác của BĐS đó chuyển sang Thất bại.")
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    public ResponseEntity<ApiResponse<GiaoDichDetailResponse>> createGiaoDich(
            @Valid @RequestBody GiaoDichRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(giaoDichService.createGiaoDich(request), MSG_THEM_THANH_CONG));
    }

    @Operation(
            summary = "Sửa giao dịch",
            description = "SRS 5.8.4. Cùng kiểm tra như thêm giao dịch. Admin sửa được mọi giao dịch, nhân viên chỉ "
                    + "sửa được giao dịch của mình đang Đang xử lý (E2) và không đổi được nhân viên. Bỏ trạng thái "
                    + "Thành công hoặc đổi sang BĐS khác thì BĐS cũ trở về Có sẵn (E3). Chuyển sang Thành công thì "
                    + "BĐS chuyển Đã bán và các giao dịch Đang xử lý khác của BĐS đó chuyển Thất bại (E4).")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    public ApiResponse<GiaoDichDetailResponse> updateGiaoDich(
            @PathVariable Long id, @Valid @RequestBody GiaoDichRequest request) {
        return ApiResponse.ok(giaoDichService.updateGiaoDich(id, request), MSG_SUA_THANH_CONG);
    }

    @Operation(
            summary = "Xóa giao dịch",
            description = "Nút Xóa ở danh sách và trang chi tiết giao dịch. Xóa mềm. "
                    + "Không xóa được giao dịch Thành công. Admin xóa được mọi giao dịch còn lại; "
                    + "nhân viên chỉ xóa được giao dịch của mình đang ở trạng thái Đang xử lý.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    public ApiResponse<Void> deleteGiaoDich(@PathVariable Long id) {
        giaoDichService.deleteGiaoDich(id);
        return ApiResponse.ok(null, MSG_XOA_THANH_CONG);
    }
}
