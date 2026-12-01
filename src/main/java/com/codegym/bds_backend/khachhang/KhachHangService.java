package com.codegym.bds_backend.khachhang;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.VaiTro;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangListItemResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.LoaiKhachHang;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class KhachHangService {
    private static final String MSG_NOT_FOUND = "Không tìm thấy khách hàng";

    private final KhachHangRepository khachHangRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    @Transactional(readOnly = true)
    public PageResponse<KhachHangListItemResponse> findDanhSachKhachHang(
            String keyword, LoaiKhachHang loaiKh, Pageable pageable, JwtPrincipal principal) {
        boolean isAdmin = isAdmin(principal);
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        Boolean laKhMua = loaiKh == LoaiKhachHang.MUA ? Boolean.TRUE : null;
        Boolean laKhBan = loaiKh == LoaiKhachHang.BAN ? Boolean.TRUE : null;

        Page<KhachHang> page = khachHangRepository.searchKhachHang(
                cleanKeyword, laKhMua, laKhBan, isAdmin, pageable);
        return PageResponse.of(page.map(kh -> KhachHangListItemResponse.fromEntity(kh, isAdmin)));
    }

    @Transactional(readOnly = true)
    public KhachHangResponse findKhachHangById(Long id, JwtPrincipal principal) {
        KhachHang khachHang = khachHangRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(MSG_NOT_FOUND));
        TaiKhoan taiKhoan = taiKhoanRepository.findByKhachHangId(id).orElse(null);
        return KhachHangResponse.fromEntity(khachHang, taiKhoan, isAdmin(principal));
    }

    private static boolean isAdmin(JwtPrincipal principal) {
        return principal != null
                && principal.roles() != null
                && principal.roles().contains(VaiTro.ADMIN.authority());
    }
}
