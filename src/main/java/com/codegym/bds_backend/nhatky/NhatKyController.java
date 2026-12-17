package com.codegym.bds_backend.nhatky;

import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.nhatky.dto.NhatKyResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/nhat-ky")
@RequiredArgsConstructor
@Tag(name = "Nhật ký hoạt động", description = "Tra cứu nhật ký hoạt động của hệ thống")
public class NhatKyController {
    private final NhatKyService nhatKyService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Tra cứu nhật ký hoạt động theo hành động, khoảng ngày và từ khóa (Dành cho Admin)")
    public ApiResponse<PageResponse<NhatKyResponse>> findNhatKy(
            @RequestParam(required = false) HanhDongNhatKy hanhDong,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(nhatKyService.findNhatKy(hanhDong, tuNgay, denNgay, tuKhoa, page, size));
    }
}
