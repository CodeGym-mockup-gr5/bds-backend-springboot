package com.codegym.bds_backend.batdongsan;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanKhachHangItemResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanKhachHangPageResponse;
import com.codegym.bds_backend.batdongsan.dto.KhachHangBdsSummaryResponse;
import com.codegym.bds_backend.batdongsan.dto.ThongKeBdsKhachHangResponse;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BatDongSanKhachHangService {
    private static final int SIZE_TOI_DA = 100;
    private static final int KEEP_TRAILING_EMPTY_PARTS = -1;
    private static final String DEFAULT_SORT_FIELD = "ngayDang";
    private static final String ID_FIELD = "id";
    private static final Set<String> SORTABLE_FIELDS = Set.of("ngayDang", "gia", "dienTich", "giaM2", "id");

    private final BatDongSanKhachHangRepository batDongSanKhachHangRepository;
    private final KhachHangRepository khachHangRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    public BatDongSanKhachHangPageResponse findBatDongSanCuaKhachHang(
            Long taiKhoanId,
            Long khachHangId,
            TinhTrangBds tinhTrang,
            String tuKhoa,
            int page,
            int size,
            String sort) {
        TaiKhoan taiKhoan = kiemTraTaiKhoanHopLeVaQuyenXem(taiKhoanId, khachHangId);
        Pageable pageable = taoPageable(page, size, sort);

        KhachHang khachHang = khachHangRepository.findById(khachHangId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khách hàng"));

        boolean hienSoDienThoai = coQuyenXemSoDienThoai(taiKhoan, khachHangId);
        KhachHangBdsSummaryResponse khachHangSummary = toKhachHangSummary(khachHang, hienSoDienThoai);
        ThongKeBdsKhachHangResponse thongKe = tinhThongKeBdsKhachHang(khachHangId);

        Page<BatDongSanKhachHangItemResponse> danhSachPage = batDongSanKhachHangRepository
                .findAll(BatDongSanKhachHangSpecification.filterBatDongSan(khachHangId, tinhTrang, tuKhoa), pageable)
                .map(bds -> toItemResponse(bds, khachHangSummary));

        log.info("Tài khoản id={} xem danh sách BĐS của khách hàng id={} ({} kết quả)",
                taiKhoanId, khachHangId, danhSachPage.getTotalElements());

        return new BatDongSanKhachHangPageResponse(
                khachHangSummary,
                thongKe,
                PageResponse.of(danhSachPage));
    }

    private TaiKhoan kiemTraTaiKhoanHopLeVaQuyenXem(Long taiKhoanId, Long khachHangId) {
        if (taiKhoanId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập");
        }
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuById(taiKhoanId)
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại hoặc không còn hiệu lực"));
        if (taiKhoan.isBiKhoa()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa");
        }
        if (taiKhoan.getNhanVien() != null) {
            return taiKhoan;
        }
        KhachHang khachHangDangNhap = taiKhoan.getKhachHang();
        if (khachHangDangNhap != null && khachHangDangNhap.getId().equals(khachHangId)) {
            return taiKhoan;
        }
        if (khachHangDangNhap != null) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "Bạn chỉ được xem bất động sản của chính mình");
        }
        throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện chức năng này");
    }

    private static boolean coQuyenXemSoDienThoai(TaiKhoan taiKhoan, Long khachHangId) {
        if (taiKhoan.getNhanVien() != null && taiKhoan.getNhanVien().isLaAdmin()) {
            return true;
        }
        return taiKhoan.getKhachHang() != null && taiKhoan.getKhachHang().getId().equals(khachHangId);
    }

    private ThongKeBdsKhachHangResponse tinhThongKeBdsKhachHang(Long khachHangId) {
        Map<TinhTrangBds, Long> demTheoTinhTrang = new EnumMap<>(TinhTrangBds.class);
        List<SoLuongBdsTheoTinhTrang> ketQua =
                batDongSanKhachHangRepository.countByKhachHangIdGroupByTinhTrang(khachHangId);
        if (ketQua != null) {
            for (SoLuongBdsTheoTinhTrang dong : ketQua) {
                if (dong.tinhTrang() != null) {
                    demTheoTinhTrang.put(dong.tinhTrang(), dong.soLuong());
                }
            }
        }
        long coSan = demTheoTinhTrang.getOrDefault(TinhTrangBds.CO_SAN, 0L);
        long daBan = demTheoTinhTrang.getOrDefault(TinhTrangBds.DA_BAN, 0L);
        return new ThongKeBdsKhachHangResponse(coSan + daBan, coSan, daBan);
    }

    private static KhachHangBdsSummaryResponse toKhachHangSummary(
            KhachHang khachHang, boolean hienSoDienThoai) {
        String maKh = StringUtils.hasText(khachHang.getMaKh())
                ? khachHang.getMaKh().trim()
                : MaHienThi.format(MaHienThi.KHACH_HANG, khachHang.getId());
        return new KhachHangBdsSummaryResponse(
                khachHang.getId(),
                maKh,
                khachHang.getHoTen(),
                hienSoDienThoai ? khachHang.getSoDienThoai() : null);
    }

    private static BatDongSanKhachHangItemResponse toItemResponse(
            BatDongSan bds, KhachHangBdsSummaryResponse khachHang) {
        String maBds = StringUtils.hasText(bds.getMaBds())
                ? bds.getMaBds().trim()
                : MaHienThi.format(MaHienThi.BAT_DONG_SAN, bds.getId());
        BigDecimal giaM2 = bds.getGiaM2();
        if (giaM2 == null && bds.getGia() != null && bds.getDienTich() != null
                && bds.getDienTich().compareTo(BigDecimal.ZERO) > 0) {
            giaM2 = bds.getGia().divide(bds.getDienTich(), 0, RoundingMode.HALF_UP);
        }
        return new BatDongSanKhachHangItemResponse(
                bds.getId(),
                maBds,
                khachHang.id(),
                khachHang.maKh(),
                khachHang.hoTen(),
                bds.getLoaiBds(),
                bds.getDiaChi(),
                bds.getViTri(),
                bds.getHuong(),
                bds.getDienTich(),
                bds.getGia(),
                giaM2,
                bds.getPhapLy(),
                bds.getTinhTrang(),
                bds.getGhiChu(),
                bds.getNgayDang());
    }

    private static Pageable taoPageable(int page, int size, String sortParam) {
        if (page < 0) {
            throw BadRequestException.fieldError("page", "Số trang phải lớn hơn hoặc bằng 0");
        }
        if (size < 1 || size > SIZE_TOI_DA) {
            throw BadRequestException.fieldError("size", "Kích thước trang phải từ 1 đến 100");
        }
        return PageRequest.of(page, size, buildSort(sortParam));
    }

    private static Sort buildSort(String sortParam) {
        Sort tieBreaker = Sort.by(Sort.Direction.DESC, ID_FIELD);
        if (!StringUtils.hasText(sortParam)) {
            return Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD).and(tieBreaker);
        }
        String[] parts = sortParam.split(",", KEEP_TRAILING_EMPTY_PARTS);
        String field = parts[0].trim();
        if (parts.length > 2 || !SORTABLE_FIELDS.contains(field)) {
            throw BadRequestException.fieldError("sort", "Tiêu chí sắp xếp không hợp lệ");
        }
        Sort.Direction direction = parts.length == 2 ? parseDirection(parts[1]) : Sort.Direction.ASC;
        Sort sort = Sort.by(direction, field);
        return ID_FIELD.equals(field) ? sort : sort.and(tieBreaker);
    }

    private static Sort.Direction parseDirection(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw BadRequestException.fieldError("sort", "Tiêu chí sắp xếp không hợp lệ");
        };
    }
}
