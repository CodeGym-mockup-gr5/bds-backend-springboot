package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Giao dịch", description = "Quản lý giao dịch (SRS 5.8)")
@RestController
@RequestMapping("/api/v1/giao-dich")
@RequiredArgsConstructor
public class GiaoDichController {

    private final GiaoDichService giaoDichService;

    @Operation(
            summary = "Xem danh sách giao dịch",
            description = "SRS 5.8.1. Chỉ Admin và nhân viên. Tìm theo từ khóa trong mã GD, mã hoặc tên nhân viên, "
                    + "mã hoặc tên bên mua, bên bán và mã BĐS. Mới nhất trước theo ngày giao dịch, "
                    + "mặc định 10 dòng mỗi trang.")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'NHAN_VIEN')")
    public ApiResponse<PageResponse<GiaoDichListItemResponse>> searchGiaoDich(
            @Valid @ParameterObject GiaoDichSearchRequest request) {
        return ApiResponse.ok(giaoDichService.searchGiaoDich(request));
    }
}
