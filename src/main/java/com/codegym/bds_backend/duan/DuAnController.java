package com.codegym.bds_backend.duan;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanListItemResponse;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.duan.dto.DuAnCardResponse;
import com.codegym.bds_backend.duan.dto.DuAnDetailResponse;
import com.codegym.bds_backend.duan.dto.DuAnLuaChonResponse;
import com.codegym.bds_backend.duan.dto.DuAnRequest;
import com.codegym.bds_backend.duan.dto.DuAnSearchRequest;
import com.codegym.bds_backend.duan.dto.HinhAnhDuAnUploadResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/du-an")
@RequiredArgsConstructor
@Tag(name = "Dự án bất động sản")
public class DuAnController {
    private final DuAnService duAnService;

    @GetMapping
    @PreAuthorize("permitAll()")
    @Operation(summary = "Xem danh sách dự án",
            description = "Lọc theo loại hình, tình trạng, vị trí, từ khóa; phân trang. giaMin, giaMax tính từ "
                    + "các BĐS có sẵn trong dự án")
    public ApiResponse<PageResponse<DuAnCardResponse>> searchDuAn(
            @Valid @ParameterObject DuAnSearchRequest request) {
        return ApiResponse.ok(duAnService.searchDuAn(request));
    }

    @GetMapping("/noi-bat")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Xem danh sách dự án nổi bật")
    public ApiResponse<List<DuAnCardResponse>> getDuAnNoiBat() {
        return ApiResponse.ok(duAnService.findDuAnNoiBat());
    }

    @GetMapping("/lua-chon")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lấy danh sách id, tên dự án chưa xóa để chọn (Dành cho Admin)")
    public ApiResponse<List<DuAnLuaChonResponse>> getLuaChonDuAn(@AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(duAnService.findLuaChonDuAn(principal));
    }

    @GetMapping("/{id}")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Xem chi tiết dự án kèm hình ảnh và thống kê tin đang bán")
    public ApiResponse<DuAnDetailResponse> getChiTietDuAn(@PathVariable Long id) {
        return ApiResponse.ok(duAnService.getChiTietDuAn(id));
    }

    @GetMapping("/{id}/bat-dong-san")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Xem danh sách BĐS có sẵn trong dự án",
            description = "Thông tin chủ sở hữu trả theo vai trò người gọi như danh sách BĐS")
    public ApiResponse<PageResponse<BatDongSanListItemResponse>> getBatDongSanTrongDuAn(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang không hợp lệ") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Kích thước trang không hợp lệ")
            @Max(value = 100, message = "Kích thước trang tối đa là 100") int size) {
        return ApiResponse.ok(duAnService.searchBatDongSanTrongDuAn(id, page, size));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Thêm dự án mới, mã DA### được tự sinh (Dành cho Admin)")
    public ResponseEntity<ApiResponse<DuAnDetailResponse>> createDuAn(
            @Valid @RequestBody DuAnRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(duAnService.createDuAn(request, principal), "Thêm dự án thành công"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cập nhật dự án, danh sách ảnh gửi kèm thay thế ảnh cũ theo thứ tự (Dành cho Admin)")
    public ApiResponse<DuAnDetailResponse> updateDuAn(
            @PathVariable Long id,
            @Valid @RequestBody DuAnRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(duAnService.updateDuAn(id, request, principal), "Cập nhật dự án thành công");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Xóa mềm dự án khi không còn tin đang bán (Dành cho Admin)")
    public ApiResponse<Void> deleteDuAn(@PathVariable Long id, @AuthenticationPrincipal JwtPrincipal principal) {
        duAnService.deleteDuAn(id, principal);
        return ApiResponse.ok(null, "Xóa dự án thành công");
    }

    @PostMapping(value = "/hinh-anh", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Tải một ảnh JPG/PNG tối đa 5MB cho dự án (Dành cho Admin)")
    public ApiResponse<HinhAnhDuAnUploadResponse> uploadHinhAnh(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(duAnService.uploadHinhAnh(file, principal), "Tải ảnh lên thành công");
    }
}
