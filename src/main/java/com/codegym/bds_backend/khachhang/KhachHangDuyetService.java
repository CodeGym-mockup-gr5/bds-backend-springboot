package com.codegym.bds_backend.khachhang;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.dto.DuyetKhachHangResponse;
import com.codegym.bds_backend.khachhang.dto.KhachHangChoDuyetResponse;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class KhachHangDuyetService {
    private static final String MSG_KHONG_CHO_DUYET = "Khách hàng không ở trạng thái chờ duyệt";
    private static final String MSG_CHUA_DANG_NHAP = "Vui lòng đăng nhập";
    private static final String MSG_TAI_KHOAN_NOT_FOUND = "Không tìm thấy tài khoản";
    private static final String MSG_TAI_KHOAN_BI_KHOA = "Tài khoản đã bị khóa";
    private static final String MSG_KHONG_CO_QUYEN = "Bạn không có quyền thực hiện chức năng này";

    private final KhachHangRepository khachHangRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PageResponse<KhachHangChoDuyetResponse> getDanhSachKhachHangChoDuyet(
            Pageable pageable, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        Pageable theoIdTangDan = PageRequest.of(
                pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.ASC, "id"));
        return PageResponse.of(khachHangRepository
                .findByLaKhBanTrueAndTrangThaiDuyet(TrangThaiDuyet.CHO_DUYET, theoIdTangDan)
                .map(KhachHangDuyetService::toChoDuyetResponse));
    }

    @Transactional
    public DuyetKhachHangResponse approveKhachHang(Long id, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        KhachHang khachHang = findKhachHangChoDuyetForUpdate(id);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        khachHang.setLyDoTuChoi(null);
        log.info("hanhDong=DUYET_DANG_TIN_BAN doiTuong=KHACH_HANG id={} maKh={} ketQua=THANH_CONG",
                khachHang.getId(), khachHang.getMaKh());
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.DUYET_KHACH_HANG, "KHACH_HANG",
                khachHang.getId(), "maKh=" + khachHang.getMaKh()));
        return toDuyetResponse(khachHang);
    }

    @Transactional
    public DuyetKhachHangResponse rejectKhachHang(Long id, String lyDo, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        KhachHang khachHang = findKhachHangChoDuyetForUpdate(id);
        khachHang.setTrangThaiDuyet(TrangThaiDuyet.TU_CHOI);
        khachHang.setLyDoTuChoi(lyDo.trim());
        log.info("hanhDong=TU_CHOI_DANG_TIN_BAN doiTuong=KHACH_HANG id={} maKh={} ketQua=THANH_CONG",
                khachHang.getId(), khachHang.getMaKh());
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.TU_CHOI_KHACH_HANG,
                "KHACH_HANG", khachHang.getId(), "maKh=" + khachHang.getMaKh()));
        return toDuyetResponse(khachHang);
    }

    private KhachHang findKhachHangChoDuyetForUpdate(Long id) {
        KhachHang khachHang = khachHangRepository.findForUpdateById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khách hàng"));
        if (!khachHang.isLaKhBan() || khachHang.getTrangThaiDuyet() != TrangThaiDuyet.CHO_DUYET) {
            throw new BusinessException(MSG_KHONG_CHO_DUYET);
        }
        return khachHang;
    }

    private void kiemTraAdminHopLe(JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, MSG_CHUA_DANG_NHAP);
        }
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuById(principal.userId())
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new NotFoundException(MSG_TAI_KHOAN_NOT_FOUND));
        if (taiKhoan.isBiKhoa()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_TAI_KHOAN_BI_KHOA);
        }
        if (taiKhoan.getNhanVien() == null || !taiKhoan.getNhanVien().isLaAdmin()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_KHONG_CO_QUYEN);
        }
    }

    private static DuyetKhachHangResponse toDuyetResponse(KhachHang khachHang) {
        return new DuyetKhachHangResponse(khachHang.getId(), khachHang.getMaKh(), khachHang.isLaKhBan(),
                khachHang.getTrangThaiDuyet().name(), khachHang.getLyDoTuChoi());
    }

    private static KhachHangChoDuyetResponse toChoDuyetResponse(KhachHang khachHang) {
        return new KhachHangChoDuyetResponse(khachHang.getId(), khachHang.getMaKh(), khachHang.getHoTen(),
                khachHang.getSoDienThoai(), khachHang.getEmail(), khachHang.getSoCccd(),
                khachHang.getLyDoTuChoi());
    }
}
