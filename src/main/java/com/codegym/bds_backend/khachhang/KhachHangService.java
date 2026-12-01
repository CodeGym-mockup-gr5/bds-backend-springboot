package com.codegym.bds_backend.khachhang;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangListItemResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.LoaiKhachHang;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class KhachHangService {
    private static final String MSG_NOT_FOUND = "Không tìm thấy khách hàng";
    private static final String MSG_TAI_KHOAN_NOT_FOUND = "Không tìm thấy tài khoản";
    private static final String MSG_TAI_KHOAN_BI_KHOA = "Tài khoản đã bị khóa";
    private static final String MSG_CHI_DANH_CHO_NHAN_VIEN = "Chức năng này chỉ dành cho nhân viên";

    private final KhachHangRepository khachHangRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    @Transactional(readOnly = true)
    public PageResponse<KhachHangListItemResponse> findDanhSachKhachHang(
            String keyword, LoaiKhachHang loaiKh, Pageable pageable, JwtPrincipal principal) {
        findTaiKhoanNhanVienHopLe(principal);
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? escapeLike(keyword.trim()) : null;
        Boolean laKhMua = loaiKh == LoaiKhachHang.MUA ? Boolean.TRUE : null;
        Boolean laKhBan = loaiKh == LoaiKhachHang.BAN ? Boolean.TRUE : null;

        Page<KhachHang> page = khachHangRepository.searchKhachHang(
                cleanKeyword, laKhMua, laKhBan, pageable);
        return PageResponse.of(page.map(KhachHangListItemResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public KhachHangResponse findKhachHangById(Long id, JwtPrincipal principal) {
        boolean laAdmin = findTaiKhoanNhanVienHopLe(principal).getNhanVien().isLaAdmin();
        KhachHang khachHang = khachHangRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(MSG_NOT_FOUND));
        TaiKhoan taiKhoan = taiKhoanRepository.findByKhachHangId(id).orElse(null);
        return KhachHangResponse.fromEntity(khachHang, taiKhoan, laAdmin);
    }

    private TaiKhoan findTaiKhoanNhanVienHopLe(JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập");
        }
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuById(principal.userId())
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new NotFoundException(MSG_TAI_KHOAN_NOT_FOUND));
        if (taiKhoan.isBiKhoa()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_TAI_KHOAN_BI_KHOA);
        }
        if (taiKhoan.getNhanVien() == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_CHI_DANH_CHO_NHAN_VIEN);
        }
        return taiKhoan;
    }

    static String escapeLike(String giaTri) {
        return giaTri
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
