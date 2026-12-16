package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NhuCauKhachHangService {
    private static final int SIZE_MAC_DINH = 10;
    private static final int SIZE_TOI_DA = 50;
    private static final String MSG_CHI_DANH_CHO_KHACH = "Chức năng này chỉ dành cho khách hàng";
    private static final String MSG_CHI_DANH_CHO_NHAN_VIEN = "Chức năng này chỉ dành cho nhân viên";
    private static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int SO_NHU_CAU_HOAT_DONG_TOI_DA = 5;
    private static final int SO_LAN_TAO_MOI_NGAY_TOI_DA = 3;
    private static final List<TrangThaiNhuCau> TRANG_THAI_HOAT_DONG =
            List.of(TrangThaiNhuCau.CHO_DUYET, TrangThaiNhuCau.DA_DUYET);

    private final NhuCauRepository nhuCauRepository;
    private final KhachHangRepository khachHangRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    public PageResponse<NhuCauKhachHangResponse> findNhuCauCuaKhachHang(
            Long taiKhoanId, Long khachHangId, NhuCauKhachHangFilter filter, int page, int size) {
        TaiKhoan taiKhoan = findTaiKhoanHopLe(taiKhoanId);
        kiemTraQuyenXemNhuCau(taiKhoan, khachHangId);
        return searchNhuCau(khachHangId, filter, trangThaiDuocXem(taiKhoan), page, size);
    }

    public PageResponse<NhuCauKhachHangResponse> findNhuCauCuaToi(
            Long taiKhoanId, NhuCauKhachHangFilter filter, int page, int size) {
        TaiKhoan taiKhoan = findTaiKhoanHopLe(taiKhoanId);
        KhachHang khachHang = taiKhoan.getKhachHang();
        if (khachHang == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_CHI_DANH_CHO_KHACH);
        }
        return searchNhuCau(khachHang.getId(), filter, null, page, size);
    }

    @Transactional
    public NhuCauKhachHangResponse createNhuCauCuaToi(Long taiKhoanId, NhuCauRequest request) {
        KhachHang khachHang = findKhachHangCuaTaiKhoan(taiKhoanId);
        lockKhachHang(khachHang);
        kiemTraGioiHanTaoMoi(khachHang.getId());
        kiemTraTrungNhuCau(khachHang.getId(), request, null);
        NhuCau nhuCau = saveNhuCauMoi(khachHang, request, TrangThaiNhuCau.DA_DUYET);
        log.info("Tài khoản id={} tạo nhu cầu {} và hiển thị ngay", taiKhoanId, nhuCau.getMaNc());
        return NhuCauKhachHangResponse.fromEntity(nhuCau, khachHang);
    }

    @Transactional
    public NhuCauKhachHangResponse createNhuCauChoKhachHang(
            Long taiKhoanId, Long khachHangId, NhuCauRequest request) {
        TaiKhoan taiKhoan = findTaiKhoanHopLe(taiKhoanId);
        if (taiKhoan.getNhanVien() == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_CHI_DANH_CHO_NHAN_VIEN);
        }
        KhachHang khachHang = khachHangRepository
                .findById(khachHangId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khách hàng"));
        NhuCau nhuCau = saveNhuCauMoi(khachHang, request, TrangThaiNhuCau.DA_DUYET);
        log.info("Tài khoản id={} tạo nhu cầu {} cho khách hàng id={}", taiKhoanId, nhuCau.getMaNc(), khachHangId);
        return NhuCauKhachHangResponse.fromEntity(nhuCau, khachHang);
    }

    @Transactional
    public NhuCauKhachHangResponse resubmitNhuCau(Long taiKhoanId, Long nhuCauId, NhuCauRequest request) {
        KhachHang khachHang = findKhachHangCuaTaiKhoan(taiKhoanId);
        lockKhachHang(khachHang);
        NhuCau nhuCau = nhuCauRepository.findForUpdateWithKhachHangById(nhuCauId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhu cầu"));
        if (!nhuCau.getKhachHang().getId().equals(khachHang.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn chỉ được sửa nhu cầu của chính mình");
        }
        if (nhuCau.getTrangThai() != TrangThaiNhuCau.TU_CHOI) {
            throw new BusinessException("Chỉ sửa được nhu cầu bị từ chối");
        }
        kiemTraTrungNhuCau(khachHang.getId(), request, nhuCau.getId());
        ganThongTin(nhuCau, request);
        nhuCau.setTrangThai(TrangThaiNhuCau.DA_DUYET);
        nhuCau.setLyDoTuChoi(null);
        log.info("Tài khoản id={} sửa và gửi lại nhu cầu {}", taiKhoanId, nhuCau.getMaNc());
        return NhuCauKhachHangResponse.fromEntity(nhuCau, khachHang);
    }

    @Transactional
    public void deleteNhuCau(Long taiKhoanId, Long nhuCauId) {
        KhachHang khachHang = findKhachHangCuaTaiKhoan(taiKhoanId);
        NhuCau nhuCau = nhuCauRepository.findForUpdateWithKhachHangById(nhuCauId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhu cầu"));
        if (!nhuCau.getKhachHang().getId().equals(khachHang.getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn chỉ được xóa nhu cầu của chính mình");
        }
        nhuCauRepository.delete(nhuCau);
        log.info("Tài khoản id={} xóa nhu cầu {}", taiKhoanId, nhuCau.getMaNc());
    }

    private KhachHang findKhachHangCuaTaiKhoan(Long taiKhoanId) {
        KhachHang khachHang = findTaiKhoanHopLe(taiKhoanId).getKhachHang();
        if (khachHang == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_CHI_DANH_CHO_KHACH);
        }
        return khachHang;
    }

    private void lockKhachHang(KhachHang khachHang) {
        khachHangRepository.findForUpdateById(khachHang.getId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khách hàng"));
    }

    private void kiemTraGioiHanTaoMoi(Long khachHangId) {
        long soDangHoatDong = nhuCauRepository.countByKhachHangIdAndTrangThaiIn(khachHangId, TRANG_THAI_HOAT_DONG);
        if (soDangHoatDong >= SO_NHU_CAU_HOAT_DONG_TOI_DA) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Bạn đã có 5 nhu cầu đang hoạt động. Vui lòng xóa bớt trước khi thêm mới");
        }
        LocalDateTime dauNgay = LocalDate.now(MUI_GIO_VN).atStartOfDay();
        long soLanTaoHomNay = nhuCauRepository.countNhuCauDaTaoKeCaDaXoa(khachHangId, dauNgay, dauNgay.plusDays(1));
        if (soLanTaoHomNay >= SO_LAN_TAO_MOI_NGAY_TOI_DA) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Bạn chỉ được tạo tối đa 3 nhu cầu mỗi ngày");
        }
    }

    private void kiemTraTrungNhuCau(Long khachHangId, NhuCauRequest request, Long nhuCauBoQuaId) {
        boolean trung = nhuCauRepository.findByKhachHangIdAndTrangThaiNot(khachHangId, TrangThaiNhuCau.TU_CHOI)
                .stream()
                .filter(nhuCau -> !nhuCau.getId().equals(nhuCauBoQuaId))
                .anyMatch(nhuCau -> giongHet(nhuCau, request));
        if (trung) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Bạn đã có nhu cầu giống hệt");
        }
    }

    private static boolean giongHet(NhuCau nhuCau, NhuCauRequest request) {
        return nhuCau.getLoaiBds() == request.loaiBds()
                && nhuCau.getViTri() == request.viTri()
                && bangNhau(nhuCau.getDienTichMin(), request.dienTichMin())
                && bangNhau(nhuCau.getDienTichMax(), request.dienTichMax())
                && Objects.equals(nhuCau.getGiaMin(), request.giaMin())
                && Objects.equals(nhuCau.getGiaMax(), request.giaMax());
    }

    private static boolean bangNhau(BigDecimal a, BigDecimal b) {
        return a == null ? b == null : b != null && a.compareTo(b) == 0;
    }

    private NhuCau saveNhuCauMoi(KhachHang khachHang, NhuCauRequest request, TrangThaiNhuCau trangThai) {
        if (!khachHang.isLaKhMua()) {
            khachHang.setLaKhMua(true);
        }
        NhuCau nhuCau = new NhuCau();
        nhuCau.setKhachHang(khachHang);
        ganThongTin(nhuCau, request);
        nhuCau.setTrangThai(trangThai);
        nhuCau.setCreatedAt(LocalDateTime.now(MUI_GIO_VN));
        nhuCau = nhuCauRepository.saveAndFlush(nhuCau);
        nhuCau.setMaNc(MaHienThi.format(MaHienThi.NHU_CAU, nhuCau.getId()));
        return nhuCau;
    }

    private static void ganThongTin(NhuCau nhuCau, NhuCauRequest request) {
        nhuCau.setLoaiBds(request.loaiBds());
        nhuCau.setViTri(request.viTri());
        nhuCau.setDienTichMin(request.dienTichMin());
        nhuCau.setDienTichMax(request.dienTichMax());
        nhuCau.setGiaMin(request.giaMin());
        nhuCau.setGiaMax(request.giaMax());
        nhuCau.setGhiChu(request.ghiChu());
    }

    private TaiKhoan findTaiKhoanHopLe(Long taiKhoanId) {
        return taiKhoanRepository
                .findWithChuSoHuuById(taiKhoanId)
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));
    }

    private void kiemTraQuyenXemNhuCau(TaiKhoan taiKhoan, Long khachHangId) {
        if (taiKhoan.getNhanVien() != null) {
            return;
        }
        KhachHang chuSoHuu = taiKhoan.getKhachHang();
        if (chuSoHuu == null || !chuSoHuu.getId().equals(khachHangId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn chỉ được xem nhu cầu của chính mình");
        }
    }

    private static TrangThaiNhuCau trangThaiDuocXem(TaiKhoan taiKhoan) {
        boolean laNhanVienThuong = taiKhoan.getNhanVien() != null && !taiKhoan.getNhanVien().isLaAdmin();
        return laNhanVienThuong ? TrangThaiNhuCau.DA_DUYET : null;
    }

    private PageResponse<NhuCauKhachHangResponse> searchNhuCau(
            Long khachHangId, NhuCauKhachHangFilter filter, TrangThaiNhuCau trangThai, int page, int size) {
        KhachHang khachHang = khachHangRepository
                .findById(khachHangId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khách hàng"));
        Pageable pageable = PageRequest.of(
                Math.max(page, 0), chuanHoaSize(size), Sort.by(Sort.Direction.DESC, "id"));
        Page<NhuCau> ketQua = nhuCauRepository.findAll(
                NhuCauSpecification.timNhuCauCuaKhachHang(khachHangId, filter, trangThai), pageable);
        log.info("Tìm thấy {} nhu cầu của khách hàng id={}", ketQua.getTotalElements(), khachHangId);
        return PageResponse.of(ketQua.map(nhuCau -> NhuCauKhachHangResponse.fromEntity(nhuCau, khachHang)));
    }

    private static int chuanHoaSize(int size) {
        if (size <= 0) {
            return SIZE_MAC_DINH;
        }
        return Math.min(size, SIZE_TOI_DA);
    }
}
