package com.codegym.bds_backend.khachhang;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.auth.TaiKhoanService;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.giaodich.GiaoDichRepository;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import com.codegym.bds_backend.khachhang.dto.CreateKhachHangRequest;
import com.codegym.bds_backend.khachhang.dto.KhachHangListItemResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.LoaiKhachHang;
import com.codegym.bds_backend.khachhang.dto.UpdateKhachHangRequest;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import com.codegym.bds_backend.nhucau.NhuCauRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class KhachHangService {
    private static final String MSG_NOT_FOUND = "Không tìm thấy khách hàng";
    private static final String MSG_CHON_LOAI_KH = "Vui lòng chọn ít nhất một loại khách hàng";
    private static final String MSG_KHACH_BAN_CAN_CCCD = "Khách bán cần có số CCCD";
    private static final String MSG_TAI_KHOAN_NOT_FOUND = "Không tìm thấy tài khoản";
    private static final String MSG_TAI_KHOAN_BI_KHOA = "Tài khoản đã bị khóa";
    private static final String MSG_CHI_DANH_CHO_NHAN_VIEN = "Chức năng này chỉ dành cho nhân viên";
    private static final String MSG_KHONG_CO_QUYEN = "Bạn không có quyền thực hiện chức năng này";
    private static final String MSG_DANG_CO_GIAO_DICH = "Khách hàng đang có giao dịch, không thể xóa";
    private static final String MSG_DA_CO_LICH_SU_GIAO_DICH = "Khách hàng đã có lịch sử giao dịch, không thể xóa";
    private static final String MSG_CO_BDS_DA_BAN = "Khách hàng có bất động sản đã bán, không thể xóa";

    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final TaiKhoanService taiKhoanService;
    private final GiaoDichRepository giaoDichRepository;
    private final NhuCauRepository nhuCauRepository;
    private final BatDongSanRepository batDongSanRepository;
    private final ApplicationEventPublisher eventPublisher;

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

    @Transactional
    public KhachHangResponse createKhachHang(CreateKhachHangRequest request, JwtPrincipal principal) {
        boolean laAdmin = findTaiKhoanNhanVienHopLe(principal).getNhanVien().isLaAdmin();
        validateLoaiKhachHang(request.laKhMua(), request.laKhBan());

        String email = request.email();
        String tenDangNhap = request.tenDangNhap();
        if (tenDangNhap != null) {
            if (email == null) {
                throw BadRequestException.fieldError("email", "Vui lòng nhập email khi tạo tài khoản đăng nhập");
            }
            if (taiKhoanRepository.existsByTenDangNhap(tenDangNhap)) {
                throw BusinessException.fieldConflict("tenDangNhap", "Tên đăng nhập đã tồn tại");
            }
        }

        if (email != null && (khachHangRepository.existsByEmailIgnoreCase(email)
                || nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted(email))) {
            throw BusinessException.fieldConflict("email", "Email đã được sử dụng");
        }

        String soCccd = request.soCccd();
        if (request.laKhBan() && soCccd == null) {
            throw BadRequestException.fieldError("soCccd", MSG_KHACH_BAN_CAN_CCCD);
        }
        if (soCccd != null && khachHangRepository.countAllSoCccdIncludingDeleted(soCccd) > 0) {
            throw BusinessException.fieldConflict("soCccd", "Số CCCD đã tồn tại");
        }

        KhachHang kh = new KhachHang();
        kh.setHoTen(request.hoTen().trim());
        kh.setLaKhMua(request.laKhMua());
        kh.setLaKhBan(request.laKhBan());
        kh.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        kh.setNgaySinh(request.ngaySinh());
        kh.setGioiTinh(request.gioiTinh());
        kh.setDiaChi(request.diaChi());
        kh.setSoDienThoai(request.soDienThoai().trim());
        kh.setEmail(email);
        kh.setSoCccd(soCccd);

        kh = khachHangRepository.saveAndFlush(kh);
        kh.setMaKh(MaHienThi.format(MaHienThi.KHACH_HANG, kh.getId()));

        TaiKhoan taiKhoan = null;
        if (tenDangNhap != null) {
            taiKhoan = taiKhoanService.createTaiKhoanChoKhachHang(kh, tenDangNhap);
        }

        log.info("Tạo mới khách hàng thành công, id: {}, mã: {}", kh.getId(), kh.getMaKh());
        return KhachHangResponse.fromEntity(kh, taiKhoan, laAdmin);
    }

    @Transactional
    public KhachHangResponse updateKhachHang(Long id, UpdateKhachHangRequest request, JwtPrincipal principal) {
        findAdminHopLe(principal);
        validateLoaiKhachHang(request.laKhMua(), request.laKhBan());

        KhachHang kh = khachHangRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(MSG_NOT_FOUND));
        validateBoLoaiKhachHang(kh, request.laKhMua(), request.laKhBan());
        TaiKhoan taiKhoan = taiKhoanRepository.findByKhachHangId(id).orElse(null);

        String newEmail = request.email();
        if (taiKhoan != null && newEmail == null) {
            throw BadRequestException.fieldError("email", "Khách hàng đã có tài khoản, không thể bỏ trống email");
        }
        if (newEmail != null && !newEmail.equalsIgnoreCase(kh.getEmail())) {
            if (khachHangRepository.existsByEmailIgnoreCaseAndIdNot(newEmail, id)
                    || nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted(newEmail)) {
                throw BusinessException.fieldConflict("email", "Email đã được sử dụng");
            }
        }

        String newSoCccd = request.soCccd();
        if (request.laKhBan() && newSoCccd == null) {
            throw BadRequestException.fieldError("soCccd", MSG_KHACH_BAN_CAN_CCCD);
        }
        if (newSoCccd != null && !newSoCccd.equals(kh.getSoCccd())
                && khachHangRepository.countSoCccdIncludingDeleted(newSoCccd, id) > 0) {
            throw BusinessException.fieldConflict("soCccd", "Số CCCD đã tồn tại");
        }

        boolean doiLoaiKhachBan = kh.isLaKhBan() != request.laKhBan();
        kh.setHoTen(request.hoTen().trim());
        kh.setLaKhMua(request.laKhMua());
        kh.setLaKhBan(request.laKhBan());
        if (doiLoaiKhachBan) {
            kh.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
            kh.setLyDoTuChoi(null);
        }
        kh.setNgaySinh(request.ngaySinh());
        kh.setGioiTinh(request.gioiTinh());
        kh.setDiaChi(request.diaChi());
        kh.setSoDienThoai(request.soDienThoai().trim());
        kh.setEmail(newEmail);
        kh.setSoCccd(newSoCccd);

        kh = khachHangRepository.save(kh);
        log.info("Cập nhật thông tin khách hàng thành công, id: {}", id);
        return KhachHangResponse.fromEntity(kh, taiKhoan, true);
    }

    @Transactional
    public void deleteKhachHang(Long id, JwtPrincipal principal) {
        findAdminHopLe(principal);
        KhachHang kh = khachHangRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(MSG_NOT_FOUND));
        if (giaoDichRepository.existsByKhachHangAndTinhTrang(id, TinhTrangGiaoDich.DANG_XU_LY)) {
            throw new BusinessException(HttpStatus.CONFLICT, MSG_DANG_CO_GIAO_DICH);
        }
        if (giaoDichRepository.existsByKhachHangId(id)) {
            throw new BusinessException(HttpStatus.CONFLICT, MSG_DA_CO_LICH_SU_GIAO_DICH);
        }
        if (batDongSanRepository.existsByKhachHangIdAndTinhTrang(id, TinhTrangBds.DA_BAN)) {
            throw new BusinessException(HttpStatus.CONFLICT, MSG_CO_BDS_DA_BAN);
        }
        khachHangRepository.delete(kh);
        LocalDateTime deletedAt = LocalDateTime.now();
        int soNhuCauDaXoa = nhuCauRepository.softDeleteByKhachHangId(id, deletedAt);
        int soBdsDaXoa = batDongSanRepository.softDeleteByKhachHangIdAndTinhTrang(
                id, TinhTrangBds.CO_SAN, deletedAt);
        log.info("hanhDong=XOA doiTuong=KHACH_HANG id={} maKh={} soNhuCauDaXoa={} soBdsCoSanDaXoa={} "
                + "ketQua=THANH_CONG", id, kh.getMaKh(), soNhuCauDaXoa, soBdsDaXoa);
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.XOA_KHACH_HANG, "KHACH_HANG", id,
                "maKh=" + kh.getMaKh() + " soNhuCauDaXoa=" + soNhuCauDaXoa + " soBdsCoSanDaXoa=" + soBdsDaXoa));
    }

    private static void validateLoaiKhachHang(boolean laKhMua, boolean laKhBan) {
        if (!laKhMua && !laKhBan) {
            throw BadRequestException.fieldError("laKhMua", MSG_CHON_LOAI_KH);
        }
    }

    private void validateBoLoaiKhachHang(KhachHang kh, boolean laKhMuaMoi, boolean laKhBanMoi) {
        if (kh.isLaKhMua() && !laKhMuaMoi) {
            long soNhuCau = nhuCauRepository.countByKhachHangId(kh.getId());
            if (soNhuCau > 0) {
                throw BusinessException.fieldConflict("laKhMua",
                        "Khách còn " + soNhuCau + " nhu cầu, không thể bỏ loại Khách mua");
            }
        }
        if (kh.isLaKhBan() && !laKhBanMoi) {
            long soBdsDangBan = batDongSanRepository.countByKhachHangIdAndTinhTrang(kh.getId(), TinhTrangBds.CO_SAN);
            if (soBdsDangBan > 0) {
                throw BusinessException.fieldConflict("laKhBan",
                        "Khách còn " + soBdsDangBan + " BĐS đang bán, không thể bỏ loại Khách bán");
            }
        }
    }

    private TaiKhoan findAdminHopLe(JwtPrincipal principal) {
        TaiKhoan taiKhoan = findTaiKhoanNhanVienHopLe(principal);
        if (!taiKhoan.getNhanVien().isLaAdmin()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_KHONG_CO_QUYEN);
        }
        return taiKhoan;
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
