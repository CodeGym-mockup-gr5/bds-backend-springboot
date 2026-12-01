package com.codegym.bds_backend.bieumau;

import com.codegym.bds_backend.bieumau.dto.BieuMauRequest;
import com.codegym.bds_backend.bieumau.dto.BieuMauResponse;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bieu-mau")
@RequiredArgsConstructor
@Tag(name = "Biểu mẫu", description = "Quản lý hồ sơ biểu mẫu và tệp đính kèm")
public class BieuMauController {
    private final BieuMauService bieuMauService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(summary = "Lấy danh sách biểu mẫu, mới nhất trước, mặc định 20 dòng mỗi trang")
    public ApiResponse<PageResponse<BieuMauResponse>> findBieuMau(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(bieuMauService.findBieuMau(page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    @Operation(summary = "Xem chi tiết một biểu mẫu, gồm đường dẫn để xem, tải về hoặc in tệp")
    public ApiResponse<BieuMauResponse> findBieuMauById(@PathVariable Long id) {
        return ApiResponse.ok(bieuMauService.findBieuMauById(id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Thêm biểu mẫu kèm tệp PDF, DOC, DOCX, XLS, XLSX tối đa 10MB (Admin)")
    public ResponseEntity<ApiResponse<BieuMauResponse>> createBieuMau(
            @Valid @ModelAttribute BieuMauRequest request) {
        BieuMauResponse response = bieuMauService.createBieuMau(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Thêm hồ sơ biểu mẫu thành công"));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Sửa biểu mẫu, không gửi tệp thì giữ nguyên tệp cũ (Dành cho Admin)")
    public ApiResponse<BieuMauResponse> updateBieuMau(
            @PathVariable Long id,
            @Valid @ModelAttribute BieuMauRequest request) {
        return ApiResponse.ok(bieuMauService.updateBieuMau(id, request), "Sửa hồ sơ biểu mẫu thành công");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Xóa mềm biểu mẫu (Dành cho Admin)")
    public ApiResponse<Void> deleteBieuMau(@PathVariable Long id) {
        bieuMauService.deleteBieuMau(id);
        return ApiResponse.ok(null, "Xóa thành công");
    }
}
