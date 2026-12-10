package com.codegym.bds_backend.duan;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSanService;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanListItemResponse;
import com.codegym.bds_backend.batdongsan.dto.HinhAnhResponse;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.html.HtmlNoiDungSanitizer;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.upload.HinhAnhCloudinaryService;
import com.codegym.bds_backend.common.util.LikeEscaper;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.duan.dto.DuAnCardResponse;
import com.codegym.bds_backend.duan.dto.DuAnDetailResponse;
import com.codegym.bds_backend.duan.dto.DuAnLuaChonResponse;
import com.codegym.bds_backend.duan.dto.DuAnRequest;
import com.codegym.bds_backend.duan.dto.DuAnSearchRequest;
import com.codegym.bds_backend.duan.dto.DuAnThongKeResponse;
import com.codegym.bds_backend.duan.dto.HinhAnhDuAnUploadResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.nodes.Element;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class DuAnService {
    private static final int TRANG_MAC_DINH = 0;
    private static final int KICH_THUOC_MAC_DINH = 10;
    private static final String THU_MUC_ANH = "du-an";
    private static final String TRUONG_TEN = "ten";
    private static final String TRUONG_DIEN_TICH_DEN = "dienTichDen";
    private static final String TRUONG_HINH_ANH = "hinhAnh";
    private static final String TRUONG_FILE = "file";
    private static final String MSG_KHONG_TIM_THAY = "Không tìm thấy dự án";
    private static final String MSG_TEN_TRUNG = "Tên dự án đã tồn tại";
    private static final String MSG_KHOANG_DIEN_TICH = "Diện tích đến phải lớn hơn hoặc bằng diện tích từ";
    private static final String MSG_ANH_KHONG_HOP_LE = "Ảnh dự án phải được tải lên hệ thống";
    private static final String MSG_CHUA_DANG_NHAP = "Vui lòng đăng nhập";
    private static final String MSG_TAI_KHOAN_NOT_FOUND = "Không tìm thấy tài khoản";
    private static final String MSG_TAI_KHOAN_BI_KHOA = "Tài khoản đã bị khóa";
    private static final String MSG_KHONG_CO_QUYEN = "Bạn không có quyền thực hiện chức năng này";

    private final DuAnRepository duAnRepository;
    private final HinhAnhDuAnRepository hinhAnhDuAnRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final BatDongSanService batDongSanService;
    private final HtmlNoiDungSanitizer htmlNoiDungSanitizer;
    private final HinhAnhCloudinaryService hinhAnhCloudinaryService;

    @Transactional(readOnly = true)
    public PageResponse<DuAnCardResponse> searchDuAn(DuAnSearchRequest request) {
        int page = request.page() == null ? TRANG_MAC_DINH : request.page();
        int size = request.size() == null ? KICH_THUOC_MAC_DINH : request.size();
        String pattern = StringUtils.hasText(request.tuKhoa()) ? LikeEscaper.containsPattern(request.tuKhoa()) : null;
        Page<DuAn> ketQua = duAnRepository.searchDuAn(request.loaiHinh(), request.tinhTrang(), request.viTri(),
                pattern, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        List<DuAnCardResponse> the = toCardResponses(ketQua.getContent());
        return new PageResponse<>(the, ketQua.getNumber(), ketQua.getSize(),
                ketQua.getTotalElements(), ketQua.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<DuAnCardResponse> findDuAnNoiBat() {
        return toCardResponses(duAnRepository.findByNoiBatTrueOrderByIdDesc());
    }

    @Transactional(readOnly = true)
    public DuAnDetailResponse getChiTietDuAn(Long id) {
        return toDetailResponse(findDuAn(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<BatDongSanListItemResponse> searchBatDongSanTrongDuAn(Long id, int page, int size) {
        findDuAn(id);
        return batDongSanService.searchBatDongSanTheoDuAn(id, page, size);
    }

    @Transactional(readOnly = true)
    public List<DuAnLuaChonResponse> findLuaChonDuAn(JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        return duAnRepository.findLuaChonDuAn();
    }

    @Transactional
    public DuAnDetailResponse createDuAn(DuAnRequest request, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        DuAn duAn = new DuAn();
        applyRequest(duAn, request, null);
        DuAn daLuu = duAnRepository.saveAndFlush(duAn);
        daLuu.setMaDuAn(MaHienThi.format(MaHienThi.DU_AN, daLuu.getId()));
        log.info("Tạo dự án thành công, id: {}", daLuu.getId());
        return toDetailResponse(daLuu);
    }

    @Transactional
    public DuAnDetailResponse updateDuAn(Long id, DuAnRequest request, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        DuAn duAn = findDuAn(id);
        applyRequest(duAn, request, id);
        duAnRepository.flush();
        log.info("Cập nhật dự án thành công, id: {}", id);
        return toDetailResponse(duAn);
    }

    @Transactional
    public void deleteDuAn(Long id, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        findDuAn(id);
        long soTinDangBan = duAnRepository.countBatDongSan(id, TinhTrangBds.CO_SAN);
        if (soTinDangBan > 0) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Không thể xóa dự án vì còn " + soTinDangBan + " tin đang bán");
        }
        int soBdsDaGo = duAnRepository.unlinkBatDongSan(id);
        duAnRepository.softDeleteById(id, LocalDateTime.now());
        log.info("Xóa mềm dự án thành công, id: {}, gỡ liên kết {} bất động sản", id, soBdsDaGo);
    }

    public HinhAnhDuAnUploadResponse uploadHinhAnh(MultipartFile file, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        hinhAnhCloudinaryService.findLoiHinhAnh(file).ifPresent(loi -> {
            throw BadRequestException.fieldError(TRUONG_FILE, loi);
        });
        return new HinhAnhDuAnUploadResponse(hinhAnhCloudinaryService.uploadHinhAnh(file, THU_MUC_ANH));
    }

    private DuAn findDuAn(Long id) {
        return duAnRepository.findWithHinhAnhById(id).orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
    }

    private void applyRequest(DuAn duAn, DuAnRequest request, Long idBoQua) {
        String ten = request.ten().trim();
        if (request.dienTichTu() != null && request.dienTichDen() != null
                && request.dienTichDen().compareTo(request.dienTichTu()) < 0) {
            throw BadRequestException.fieldError(TRUONG_DIEN_TICH_DEN, MSG_KHOANG_DIEN_TICH);
        }
        List<String> hinhAnh = request.hinhAnh() == null ? List.of() : request.hinhAnh();
        for (int i = 0; i < hinhAnh.size(); i++) {
            if (!htmlNoiDungSanitizer.isAnhCloudinary(hinhAnh.get(i))) {
                throw BadRequestException.fieldError(TRUONG_HINH_ANH + "[" + i + "]", MSG_ANH_KHONG_HOP_LE);
            }
        }
        if (duAnRepository.existsTenDuAn(ten, idBoQua)) {
            throw BusinessException.fieldConflict(TRUONG_TEN, MSG_TEN_TRUNG);
        }

        duAn.setTen(ten);
        duAn.setLoaiHinh(request.loaiHinh());
        duAn.setChuDauTu(trimToNull(request.chuDauTu()));
        duAn.setDiaChi(request.diaChi().trim());
        duAn.setViTri(request.viTri());
        duAn.setViDo(request.viDo());
        duAn.setKinhDo(request.kinhDo());
        duAn.setTinhTrang(request.tinhTrang());
        duAn.setNamBanGiao(request.namBanGiao());
        duAn.setTongDienTich(request.tongDienTich());
        duAn.setSoBlock(request.soBlock());
        duAn.setSoTang(request.soTang());
        duAn.setSoCan(request.soCan());
        duAn.setDienTichTu(request.dienTichTu());
        duAn.setDienTichDen(request.dienTichDen());
        duAn.setMoTaNgan(trimToNull(request.moTaNgan()));
        duAn.setNoiDung(sanitizeNoiDung(request.noiDung()));
        duAn.setNoiBat(Boolean.TRUE.equals(request.noiBat()));
        duAn.getHinhAnh().clear();
        for (int i = 0; i < hinhAnh.size(); i++) {
            HinhAnhDuAn anh = new HinhAnhDuAn();
            anh.setDuAn(duAn);
            anh.setDuongDan(hinhAnh.get(i).strip());
            anh.setThuTu(i);
            duAn.getHinhAnh().add(anh);
        }
    }

    private String sanitizeNoiDung(String noiDung) {
        if (!StringUtils.hasText(noiDung)) {
            return null;
        }
        Element body = htmlNoiDungSanitizer.cleanBody(noiDung);
        boolean rong = body.text().isBlank() && body.select("img").isEmpty();
        return rong ? null : body.html();
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private List<DuAnCardResponse> toCardResponses(List<DuAn> danhSach) {
        if (danhSach.isEmpty()) {
            return List.of();
        }
        List<Long> ids = danhSach.stream().map(DuAn::getId).toList();
        Map<Long, GiaDuAnRow> gia = findGiaTheoDuAn(ids);
        Map<Long, String> anhDaiDien = new HashMap<>();
        for (HinhAnhDuAn anh : hinhAnhDuAnRepository.findByDuAnIds(ids)) {
            anhDaiDien.putIfAbsent(anh.getDuAn().getId(), anh.getDuongDan());
        }
        return danhSach.stream().map(duAn -> {
            GiaDuAnRow giaDuAn = gia.get(duAn.getId());
            return new DuAnCardResponse(
                    duAn.getId(),
                    duAn.getMaDuAn(),
                    duAn.getTen(),
                    duAn.getLoaiHinh(),
                    duAn.getViTri(),
                    duAn.getDiaChi(),
                    duAn.getTinhTrang(),
                    duAn.getNamBanGiao(),
                    anhDaiDien.get(duAn.getId()),
                    giaDuAn == null ? null : giaDuAn.giaMin(),
                    giaDuAn == null ? null : giaDuAn.giaMax());
        }).toList();
    }

    private Map<Long, GiaDuAnRow> findGiaTheoDuAn(List<Long> ids) {
        return duAnRepository.findGiaTheoDuAn(ids, TinhTrangBds.CO_SAN).stream()
                .collect(Collectors.toMap(GiaDuAnRow::duAnId, Function.identity()));
    }

    private DuAnDetailResponse toDetailResponse(DuAn duAn) {
        return new DuAnDetailResponse(
                duAn.getId(),
                duAn.getMaDuAn(),
                duAn.getTen(),
                duAn.getLoaiHinh(),
                duAn.getChuDauTu(),
                duAn.getDiaChi(),
                duAn.getViTri(),
                duAn.getViDo(),
                duAn.getKinhDo(),
                duAn.getTinhTrang(),
                duAn.getNamBanGiao(),
                duAn.getTongDienTich(),
                duAn.getSoBlock(),
                duAn.getSoTang(),
                duAn.getSoCan(),
                duAn.getDienTichTu(),
                duAn.getDienTichDen(),
                duAn.getMoTaNgan(),
                duAn.getNoiDung(),
                duAn.isNoiBat(),
                duAn.getHinhAnh().stream()
                        .map(anh -> new HinhAnhResponse(anh.getId(), anh.getDuongDan(), anh.getThuTu()))
                        .toList(),
                toThongKe(findGiaTheoDuAn(List.of(duAn.getId())).get(duAn.getId())));
    }

    static DuAnThongKeResponse toThongKe(GiaDuAnRow gia) {
        if (gia == null) {
            return new DuAnThongKeResponse(0, null, null, null);
        }
        BigDecimal giaM2TrungBinh = gia.tongGiaM2() == null ? null
                : gia.tongGiaM2().divide(BigDecimal.valueOf(gia.soTinDangBan()), 0, RoundingMode.HALF_UP);
        return new DuAnThongKeResponse(gia.soTinDangBan(), gia.giaMin(), gia.giaMax(), giaM2TrungBinh);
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
}
