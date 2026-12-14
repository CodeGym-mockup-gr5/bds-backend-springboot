package com.codegym.bds_backend.hoithoai;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.response.ApiResponse;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.hoithoai.dto.GuiTinNhanRequest;
import com.codegym.bds_backend.hoithoai.dto.HoiThoaiResponse;
import com.codegym.bds_backend.hoithoai.dto.TaoHoiThoaiRequest;
import com.codegym.bds_backend.hoithoai.dto.TinNhanResponse;
import com.codegym.bds_backend.thongbao.dto.SoChuaDocResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hoi-thoai")
@RequiredArgsConstructor
@Tag(name = "Hội thoại tư vấn", description = "Chat tư vấn giữa khách hàng và nhân viên trung tâm theo từng BĐS")
public class HoiThoaiController {
    private static final String QUYEN_CHAT = "hasAnyRole('ADMIN', 'NHAN_VIEN', 'KHACH_HANG')";

    private final HoiThoaiService hoiThoaiService;

    @PostMapping
    @PreAuthorize("hasRole('KHACH_HANG')")
    @Operation(summary = "Mở hội thoại tư vấn về một BĐS (trả hội thoại cũ nếu đã có)")
    public ApiResponse<HoiThoaiResponse> createHoiThoai(
            @Valid @RequestBody TaoHoiThoaiRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(hoiThoaiService.createHoiThoai(principal.userId(), request));
    }

    @GetMapping
    @PreAuthorize(QUYEN_CHAT)
    @Operation(summary = "Danh sách hội thoại: khách thấy của mình, nhân viên và Admin thấy tất cả")
    public ApiResponse<PageResponse<HoiThoaiResponse>> findHoiThoai(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        validatePagination(page, size);
        return ApiResponse.ok(hoiThoaiService.findHoiThoai(principal.userId(), PageRequest.of(page, size)));
    }

    @GetMapping("/chua-doc")
    @PreAuthorize(QUYEN_CHAT)
    @Operation(summary = "Đếm tổng số tin nhắn chưa đọc phía người gọi")
    public ApiResponse<SoChuaDocResponse> countChuaDoc(@AuthenticationPrincipal JwtPrincipal principal) {
        return ApiResponse.ok(hoiThoaiService.countChuaDoc(principal.userId()));
    }

    @GetMapping("/{id}/tin-nhan")
    @PreAuthorize(QUYEN_CHAT)
    @Operation(summary = "Danh sách tin nhắn của hội thoại, mới nhất trước")
    public ApiResponse<PageResponse<TinNhanResponse>> findTinNhan(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        validatePagination(page, size);
        return ApiResponse.ok(hoiThoaiService.findTinNhan(principal.userId(), id, PageRequest.of(page, size)));
    }

    @PostMapping("/{id}/tin-nhan")
    @PreAuthorize(QUYEN_CHAT)
    @Operation(summary = "Gửi tin nhắn trong hội thoại")
    public ResponseEntity<ApiResponse<TinNhanResponse>> sendTinNhan(
            @PathVariable Long id,
            @Valid @RequestBody GuiTinNhanRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(hoiThoaiService.sendTinNhan(principal.userId(), id, request)));
    }

    @PatchMapping("/{id}/da-doc")
    @PreAuthorize(QUYEN_CHAT)
    @Operation(summary = "Đánh dấu hội thoại là đã đọc phía người gọi")
    public ApiResponse<Void> markDaDoc(@PathVariable Long id, @AuthenticationPrincipal JwtPrincipal principal) {
        hoiThoaiService.markDaDoc(principal.userId(), id);
        return ApiResponse.ok(null, "Đã đánh dấu hội thoại là đã đọc");
    }

    private void validatePagination(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Giá trị phân trang không hợp lệ");
        }
    }
}
