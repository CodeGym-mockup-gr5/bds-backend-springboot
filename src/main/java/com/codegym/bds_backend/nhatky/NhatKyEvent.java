package com.codegym.bds_backend.nhatky;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.enums.VaiTro;
import com.codegym.bds_backend.common.log.RequestIdFilter;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public record NhatKyEvent(
        String eventId,
        LocalDateTime thoiDiem,
        Long taiKhoanId,
        String tenDangNhap,
        String vaiTro,
        HanhDongNhatKy hanhDong,
        String doiTuong,
        String doiTuongId,
        String moTa,
        String requestId) {
    private static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int DO_DAI_TEN_DANG_NHAP = 100;
    private static final int DO_DAI_MO_TA = 500;

    public static NhatKyEvent of(HanhDongNhatKy hanhDong, Long taiKhoanId, String tenDangNhap, String vaiTro,
            String doiTuong, Object doiTuongId, String moTa) {
        return new NhatKyEvent(
                UUID.randomUUID().toString(),
                LocalDateTime.now(MUI_GIO_VN),
                taiKhoanId,
                lamSach(tenDangNhap, DO_DAI_TEN_DANG_NHAP),
                vaiTro,
                hanhDong,
                doiTuong,
                doiTuongId == null ? null : String.valueOf(doiTuongId),
                lamSach(moTa, DO_DAI_MO_TA),
                MDC.get(RequestIdFilter.MDC_REQUEST_ID));
    }

    public static NhatKyEvent ofNguoiDungHienTai(
            HanhDongNhatKy hanhDong, String doiTuong, Object doiTuongId, String moTa) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof JwtPrincipal principal) {
            return of(hanhDong, principal.userId(), principal.username(), findVaiTroChinh(principal.roles()),
                    doiTuong, doiTuongId, moTa);
        }
        return of(hanhDong, null, null, null, doiTuong, doiTuongId, moTa);
    }

    public static String findVaiTroChinh(List<String> roles) {
        if (roles == null) {
            return null;
        }
        return Arrays.stream(VaiTro.values())
                .filter(vaiTro -> roles.contains(vaiTro.authority()))
                .map(VaiTro::name)
                .findFirst()
                .orElse(null);
    }

    private static String lamSach(String giaTri, int doDaiToiDa) {
        if (giaTri == null) {
            return null;
        }
        String motDong = giaTri.replaceAll("[\\r\\n]", "_");
        return motDong.length() <= doDaiToiDa ? motDong : motDong.substring(0, doDaiToiDa);
    }
}
