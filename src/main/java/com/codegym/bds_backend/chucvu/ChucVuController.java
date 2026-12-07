package com.codegym.bds_backend.chucvu;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.chucvu.dto.ChucVuRequest;
import com.codegym.bds_backend.chucvu.dto.ChucVuResponse;
import com.codegym.bds_backend.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chuc-vu")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Chức vụ")
public class ChucVuController {
    private final ChucVuService chucVuService;

    @GetMapping
    @Operation(summary = "Xem danh sách chức vụ chưa xóa kèm số nhân viên đang giữ, sắp xếp theo tên")
    public ApiResponse<List<ChucVuResponse>> getDanhSachChucVu(@AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(chucVuService.findDanhSachChucVu(principal));
    }

    @PostMapping
    @Operation(summary = "Thêm chức vụ mới, mã CV### được tự sinh")
    public ResponseEntity<ApiResponse<ChucVuResponse>> postThemChucVu(
            @Valid @RequestBody ChucVuRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(chucVuService.createChucVu(request, principal), "Thêm chức vụ thành công"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Sửa tên chức vụ, không đổi mã")
    public ApiResponse<ChucVuResponse> putCapNhatChucVu(
            @PathVariable Long id,
            @Valid @RequestBody ChucVuRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(chucVuService.updateChucVu(id, request, principal), "Cập nhật chức vụ thành công");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa mềm chức vụ, nhân viên đang giữ vẫn giữ nguyên")
    public ApiResponse<Void> deleteChucVu(
            @PathVariable Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        chucVuService.deleteChucVu(id, principal);
        return ApiResponse.ok(null, "Xóa chức vụ thành công");
    }
}
