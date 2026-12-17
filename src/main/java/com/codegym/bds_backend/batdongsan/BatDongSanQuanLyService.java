package com.codegym.bds_backend.batdongsan;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanDetailResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLyItemResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLySearchRequest;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.duan.DuAn;
import com.codegym.bds_backend.duan.DuAnRepository;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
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
public class BatDongSanQuanLyService {

    static final String MSG_KHONG_TIM_THAY = "Không tìm thấy bất động sản";
    static final String MSG_KHONG_THE_XOA_DA_BAN = "Không thể xóa bất động sản đã bán";
    static final String MSG_DANG_CO_GIAO_DICH = "Không thể xóa bất động sản đang có giao dịch xử lý";
    static final String MSG_DA_CO_LICH_SU_GIAO_DICH = "Không thể xóa bất động sản đã có lịch sử giao dịch";
    static final String MSG_SAP_XEP = "Tiêu chí sắp xếp không hợp lệ";
    static final String MSG_DU_AN_KHONG_HOP_LE = "Dự án không tồn tại hoặc đã bị xóa";
    static final String MSG_KHOANG_DIEN_TICH = BatDongSanService.MSG_KHOANG_DIEN_TICH;
    static final String MSG_KHOANG_GIA = BatDongSanService.MSG_KHOANG_GIA;

    private static final Set<String> SORTABLE_FIELDS = Set.of("ngayDang", "id", "maBds", "tinhTrang");
    private static final String DEFAULT_SORT_FIELD = "ngayDang";
    private static final String ID_FIELD = "id";
    private static final int KEEP_TRAILING_EMPTY_PARTS = -1;

    private final BatDongSanRepository batDongSanRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final BatDongSanProperties batDongSanProperties;
    private final DuAnRepository duAnRepository;
    private final BatDongSanMapper batDongSanMapper;
    private final ApplicationEventPublisher eventPublisher;

    public PageResponse<BatDongSanQuanLyItemResponse> findDanhSachBatDongSanQuanLy(
            Long taiKhoanId, BatDongSanQuanLySearchRequest request) {
        kiemTraTaiKhoanNoiBoConHieuLuc(taiKhoanId);
        BatDongSanQuanLySearchRequest effectiveRequest = request != null
                ? request
                : new BatDongSanQuanLySearchRequest(
                        null, null, null, null, null, null, null, null, null, null, null, null, null);
        validateKhoang("dienTichDen", effectiveRequest.dienTichTu(), effectiveRequest.dienTichDen(),
                MSG_KHOANG_DIEN_TICH);
        validateKhoang("giaDen", effectiveRequest.giaTu(), effectiveRequest.giaDen(), MSG_KHOANG_GIA);
        Pageable pageable = taoPageable(effectiveRequest);

        Page<BatDongSanQuanLyItemResponse> page = batDongSanRepository
                .findAll(BatDongSanSpecifications.filterBatDongSanQuanLy(effectiveRequest), pageable)
                .map(BatDongSanQuanLyService::toQuanLyItemResponse);

        log.info("Tài khoản id={} xem danh sách bất động sản quản trị ({} kết quả)",
                taiKhoanId, page.getTotalElements());
        return PageResponse.of(page);
    }

    @Transactional
    public void deleteBatDongSan(Long taiKhoanId, Long id) {
        kiemTraTaiKhoanAdminConHieuLuc(taiKhoanId);
        BatDongSan bds = batDongSanRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        if (bds.getTinhTrang() == TinhTrangBds.DA_BAN) {
            throw new BusinessException(HttpStatus.CONFLICT, MSG_KHONG_THE_XOA_DA_BAN);
        }
        if (batDongSanRepository.existsGiaoDichByBatDongSanIdAndTinhTrang(id, TinhTrangGiaoDich.DANG_XU_LY)) {
            throw new BusinessException(HttpStatus.CONFLICT, MSG_DANG_CO_GIAO_DICH);
        }
        if (batDongSanRepository.existsGiaoDichByBatDongSanId(id)) {
            throw new BusinessException(HttpStatus.CONFLICT, MSG_DA_CO_LICH_SU_GIAO_DICH);
        }
        int soDongDaXoa = batDongSanRepository.softDeleteById(id, LocalDateTime.now());
        if (soDongDaXoa == 0) {
            throw new NotFoundException(MSG_KHONG_TIM_THAY);
        }
        log.info("hanhDong=XOA doiTuong=BAT_DONG_SAN id={} maBds={} taiKhoanAdminId={} ketQua=THANH_CONG",
                id, resolveMaBds(bds), taiKhoanId);
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.XOA_BAT_DONG_SAN, "BAT_DONG_SAN",
                id, "maBds=" + resolveMaBds(bds)));
    }

    @Transactional
    public BatDongSanDetailResponse updateDuAnCuaBatDongSan(Long taiKhoanId, Long id, Long duAnId) {
        kiemTraTaiKhoanAdminConHieuLuc(taiKhoanId);
        BatDongSan bds = batDongSanRepository.findWithChiTietById(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        DuAn duAn = duAnId == null ? null : duAnRepository.findById(duAnId)
                .orElseThrow(() -> BadRequestException.fieldError("duAnId", MSG_DU_AN_KHONG_HOP_LE));
        bds.setDuAn(duAn);
        log.info("Tài khoản Admin id={} cập nhật dự án của bất động sản id={} thành dự án id={}",
                taiKhoanId, id, duAnId);
        return batDongSanMapper.toDetailResponse(bds, true, true, true);
    }

    private TaiKhoan kiemTraTaiKhoanNoiBoConHieuLuc(Long taiKhoanId) {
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
        if (taiKhoan.getNhanVien() == null) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện chức năng này");
        }
        return taiKhoan;
    }

    private void kiemTraTaiKhoanAdminConHieuLuc(Long taiKhoanId) {
        TaiKhoan taiKhoan = kiemTraTaiKhoanNoiBoConHieuLuc(taiKhoanId);
        if (!taiKhoan.getNhanVien().isLaAdmin()) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện chức năng này");
        }
    }

    private static BatDongSanQuanLyItemResponse toQuanLyItemResponse(BatDongSan bds) {
        KhachHang khachHang = bds.getKhachHang();
        Long khachHangId = khachHang != null ? khachHang.getId() : null;
        String maKh = resolveMaKh(khachHang);
        String tenChuSoHuu = khachHang != null ? khachHang.getHoTen() : null;
        return new BatDongSanQuanLyItemResponse(
                bds.getId(),
                resolveMaBds(bds),
                khachHangId,
                maKh,
                tenChuSoHuu,
                bds.getLoaiBds(),
                bds.getDienTich(),
                bds.getGia(),
                bds.getTinhTrang(),
                bds.getNgayDang());
    }

    private static void validateKhoang(String field, BigDecimal from, BigDecimal to, String message) {
        if (from != null && to != null && from.compareTo(to) > 0) {
            throw BadRequestException.fieldError(field, message);
        }
    }

    private static String resolveMaBds(BatDongSan bds) {
        if (StringUtils.hasText(bds.getMaBds())) {
            return bds.getMaBds().trim();
        }
        return bds.getId() != null ? MaHienThi.format(MaHienThi.BAT_DONG_SAN, bds.getId()) : null;
    }

    private static String resolveMaKh(KhachHang khachHang) {
        if (khachHang == null) {
            return null;
        }
        if (StringUtils.hasText(khachHang.getMaKh())) {
            return khachHang.getMaKh().trim();
        }
        return khachHang.getId() != null ? MaHienThi.format(MaHienThi.KHACH_HANG, khachHang.getId()) : null;
    }

    private Pageable taoPageable(BatDongSanQuanLySearchRequest request) {
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? batDongSanProperties.defaultPageSize() : request.size();
        if (page < 0) {
            throw BadRequestException.fieldError("page", "Số trang phải lớn hơn hoặc bằng 0");
        }
        if (size < 1 || size > batDongSanProperties.pageMaxSize()) {
            throw BadRequestException.fieldError(
                    "size", "Kích thước trang tối đa là " + batDongSanProperties.pageMaxSize());
        }
        return PageRequest.of(page, size, buildSort(request.sort()));
    }

    private Sort buildSort(String sortParam) {
        Sort tieBreaker = Sort.by(Sort.Direction.DESC, ID_FIELD);
        if (!StringUtils.hasText(sortParam)) {
            return Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD).and(tieBreaker);
        }
        String[] parts = sortParam.split(",", KEEP_TRAILING_EMPTY_PARTS);
        String field = parts[0].trim();
        if (parts.length > 2 || !SORTABLE_FIELDS.contains(field)) {
            throw BadRequestException.fieldError("sort", MSG_SAP_XEP);
        }
        Sort.Direction direction = parts.length == 2 ? parseDirection(parts[1]) : Sort.Direction.ASC;
        Sort sort = Sort.by(direction, field);
        return ID_FIELD.equals(field) ? sort : sort.and(tieBreaker);
    }

    private Sort.Direction parseDirection(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw BadRequestException.fieldError("sort", MSG_SAP_XEP);
        };
    }
}
