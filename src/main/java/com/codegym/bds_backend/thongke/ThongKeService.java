package com.codegym.bds_backend.thongke;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import com.codegym.bds_backend.thongke.dto.GiaoDichThongKeItemResponse;
import com.codegym.bds_backend.thongke.dto.GiaoDichThongKePageResponse;
import com.codegym.bds_backend.thongke.dto.SoSanhNamResponse;
import com.codegym.bds_backend.thongke.dto.SoSanhThangItemResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeNhanVienItemResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeNhanVienResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeResponse;
import com.codegym.bds_backend.thongke.dto.ThongKeThangItemResponse;
import com.codegym.bds_backend.thongke.dto.TongKyResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ThongKeService {
    private static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String DON_VI_TIEN_VND = "VND";
    private static final String VI_TRI_MAC_DINH = "Không xác định";
    private static final int NAM_TOI_THIEU = 2000;
    private static final int NAM_TOI_DA = 2100;
    private static final int SO_THANG_TRONG_NAM = 12;
    private static final int SIZE_TOI_DA = 100;
    private static final BigDecimal MOT_TRAM = BigDecimal.valueOf(100);
    private static final Pattern TIEN_TO_HANH_CHINH = Pattern.compile(
            "^(?:quận|q\\.|huyện|thị xã|tx\\.|thành phố|tp\\.)\\s+(.+)$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern CHI_SO = Pattern.compile("^\\d+$");

    private final ThongKeRepository thongKeRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    public ThongKeResponse getThongKe(Long taiKhoanId, Integer nam, Integer thang, int page, int size) {
        kiemTraQuyenAdminConHieuLuc(taiKhoanId);

        int namHienTai = LocalDate.now(MUI_GIO_VN).getYear();
        int namChon = validateNam(nam, namHienTai);
        validateThang(thang);
        Pageable pageable = taoPageable(page, size);

        KhoangNgay kyThongKe = xacDinhKhoangNgay(namChon, thang);
        KhoangNgay caNam = xacDinhKhoangNgay(namChon, null);

        List<Integer> danhSachNam = buildDanhSachNam(namHienTai, namChon);
        ThongKeKyProjection tongHop = layTongHopKy(kyThongKe);
        ThongKeKyProjection tongHopKyTruoc = layTongHopKy(xacDinhKyTruoc(namChon, thang));
        List<ThongKeThangItemResponse> bieuDo = buildBieuDo12Thang(caNam);
        Page<GiaoDichThongKeItemResponse> trangGiaoDich = thongKeRepository
                .findChiTietGiaoDich(
                        TinhTrangGiaoDich.THANH_CONG.name(), kyThongKe.tuNgay(), kyThongKe.denNgay(), pageable)
                .map(ThongKeService::toItemResponse);

        BigDecimal tongGiaCaTrang = tinhTong(trangGiaoDich.getContent(), GiaoDichThongKeItemResponse::giaCa);
        BigDecimal tongLoiNhuanTrang = tinhTong(trangGiaoDich.getContent(), GiaoDichThongKeItemResponse::loiNhuan);
        BigDecimal tongGiaCaKy = macDinhKhong(tongHop.tongGiaCa());
        BigDecimal tongLoiNhuanKy = macDinhKhong(tongHop.tongLoiNhuan());

        log.info("Thống kê giao dịch thành công năm={} tháng={} kết quả={}",
                namChon, thang == null ? "Cả năm" : thang, tongHop.soGiaoDichThanhCong());

        return new ThongKeResponse(
                namChon,
                thang,
                danhSachNam,
                DON_VI_TIEN_VND,
                tongHop.soGiaoDichThanhCong(),
                tongLoiNhuanKy,
                bieuDo,
                PageResponse.of(trangGiaoDich),
                tongGiaCaTrang,
                tongLoiNhuanTrang,
                tongGiaCaKy,
                tongLoiNhuanKy,
                new TongKyResponse(tongHopKyTruoc.soGiaoDichThanhCong(), macDinhKhong(tongHopKyTruoc.tongLoiNhuan())),
                tinhPhanTram(BigDecimal.valueOf(tongHop.soGiaoDichThanhCong()),
                        BigDecimal.valueOf(tongHopKyTruoc.soGiaoDichThanhCong())),
                tinhPhanTram(tongLoiNhuanKy, macDinhKhong(tongHopKyTruoc.tongLoiNhuan())));
    }

    public SoSanhNamResponse compareNam(Long taiKhoanId, Integer namA, Integer namB) {
        kiemTraQuyenAdminConHieuLuc(taiKhoanId);

        int namHienTai = LocalDate.now(MUI_GIO_VN).getYear();
        int namChonA = validateNam(namA, namHienTai);
        int namChonB = namB == null ? namChonA - 1 : validateNam(namB, namHienTai);
        if (namChonA == namChonB) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Vui lòng chọn hai năm khác nhau");
        }

        Map<Integer, ThongKeNamThangProjection> duLieuA = new HashMap<>();
        Map<Integer, ThongKeNamThangProjection> duLieuB = new HashMap<>();
        for (ThongKeNamThangProjection dong : thongKeRepository.sumTheoNamThang(
                TinhTrangGiaoDich.THANH_CONG, List.of(namChonA, namChonB))) {
            (dong.nam() == namChonA ? duLieuA : duLieuB).put(dong.thang(), dong);
        }

        List<SoSanhThangItemResponse> theoThang = new ArrayList<>(SO_THANG_TRONG_NAM);
        long soGiaoDichA = 0;
        long soGiaoDichB = 0;
        BigDecimal thuNhapA = BigDecimal.ZERO;
        BigDecimal thuNhapB = BigDecimal.ZERO;
        for (int thang = 1; thang <= SO_THANG_TRONG_NAM; thang++) {
            ThongKeNamThangProjection a = duLieuA.get(thang);
            ThongKeNamThangProjection b = duLieuB.get(thang);
            long soA = a == null ? 0 : a.soGiaoDichThanhCong();
            long soB = b == null ? 0 : b.soGiaoDichThanhCong();
            BigDecimal tienA = a == null ? BigDecimal.ZERO : macDinhKhong(a.tongThuNhap());
            BigDecimal tienB = b == null ? BigDecimal.ZERO : macDinhKhong(b.tongThuNhap());
            theoThang.add(new SoSanhThangItemResponse(thang, soA, soB, tienA, tienB));
            soGiaoDichA += soA;
            soGiaoDichB += soB;
            thuNhapA = thuNhapA.add(tienA);
            thuNhapB = thuNhapB.add(tienB);
        }

        log.info("So sánh thống kê năm {} với năm {}", namChonA, namChonB);
        return new SoSanhNamResponse(
                namChonA,
                namChonB,
                theoThang,
                new TongKyResponse(soGiaoDichA, thuNhapA),
                new TongKyResponse(soGiaoDichB, thuNhapB),
                tinhPhanTram(BigDecimal.valueOf(soGiaoDichA), BigDecimal.valueOf(soGiaoDichB)),
                tinhPhanTram(thuNhapA, thuNhapB));
    }

    public ThongKeNhanVienResponse getThongKeNhanVien(Long taiKhoanId, Integer nam, Integer thang) {
        kiemTraQuyenAdminConHieuLuc(taiKhoanId);

        int namChon = validateNam(nam, LocalDate.now(MUI_GIO_VN).getYear());
        validateThang(thang);
        KhoangNgay kyThongKe = xacDinhKhoangNgay(namChon, thang);

        List<ThongKeNhanVienItemResponse> items = thongKeRepository
                .sumTheoNhanVien(TinhTrangGiaoDich.THANH_CONG.name(), kyThongKe.tuNgay(), kyThongKe.denNgay())
                .stream()
                .map(dong -> new ThongKeNhanVienItemResponse(
                        dong.getNhanVienId(),
                        dong.getMaNv() != null ? dong.getMaNv()
                                : MaHienThi.format(MaHienThi.NHAN_VIEN, dong.getNhanVienId()),
                        dong.getHoTen(),
                        dong.getSoGiaoDichThanhCong(),
                        macDinhKhong(dong.getTongGiaTri()),
                        macDinhKhong(dong.getTongThuNhap())))
                .toList();

        log.info("Thống kê theo nhân viên năm={} tháng={} số nhân viên={}",
                namChon, thang == null ? "Cả năm" : thang, items.size());
        return new ThongKeNhanVienResponse(namChon, thang, items);
    }

    public GiaoDichThongKePageResponse getChiTietGiaoDich(
            Long taiKhoanId, Integer nam, Integer thang, int page, int size) {
        kiemTraQuyenAdminConHieuLuc(taiKhoanId);

        int namHienTai = LocalDate.now(MUI_GIO_VN).getYear();
        int namChon = validateNam(nam, namHienTai);
        validateThang(thang);
        Pageable pageable = taoPageable(page, size);

        KhoangNgay kyThongKe = xacDinhKhoangNgay(namChon, thang);
        ThongKeKyProjection tongHop = layTongHopKy(kyThongKe);
        Page<GiaoDichThongKeItemResponse> trangGiaoDich = thongKeRepository
                .findChiTietGiaoDich(
                        TinhTrangGiaoDich.THANH_CONG.name(), kyThongKe.tuNgay(), kyThongKe.denNgay(), pageable)
                .map(ThongKeService::toItemResponse);

        BigDecimal tongGiaCaTrang = tinhTong(trangGiaoDich.getContent(), GiaoDichThongKeItemResponse::giaCa);
        BigDecimal tongLoiNhuanTrang = tinhTong(trangGiaoDich.getContent(), GiaoDichThongKeItemResponse::loiNhuan);

        return new GiaoDichThongKePageResponse(
                DON_VI_TIEN_VND,
                PageResponse.of(trangGiaoDich),
                tongGiaCaTrang,
                tongLoiNhuanTrang,
                macDinhKhong(tongHop.tongGiaCa()),
                macDinhKhong(tongHop.tongLoiNhuan()));
    }

    static String formatViTriBds(ViTri viTri, String diaChi) {
        String nhanViTri = "";
        if (viTri == ViTri.TRUNG_TAM) {
            nhanViTri = "Trung tâm";
        } else if (viTri == ViTri.NGOAI_O) {
            nhanViTri = "Ngoại ô";
        }
        String khuVuc = trichXuatKhuVuc(diaChi);
        if (!nhanViTri.isEmpty() && !khuVuc.isEmpty()) {
            return nhanViTri + " · " + khuVuc;
        }
        if (!nhanViTri.isEmpty()) {
            return nhanViTri;
        }
        return !khuVuc.isEmpty() ? khuVuc : VI_TRI_MAC_DINH;
    }

    private void kiemTraQuyenAdminConHieuLuc(Long taiKhoanId) {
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
        if (taiKhoan.getNhanVien() == null || !taiKhoan.getNhanVien().isLaAdmin()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện chức năng này");
        }
    }

    private ThongKeKyProjection layTongHopKy(KhoangNgay khoangNgay) {
        ThongKeKyProjection tongHop = thongKeRepository.sumTongHopTrongKy(
                TinhTrangGiaoDich.THANH_CONG, khoangNgay.tuNgay(), khoangNgay.denNgay());
        if (tongHop == null) {
            return new ThongKeKyProjection(0L, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        return tongHop;
    }

    private List<Integer> buildDanhSachNam(int namHienTai, int namChon) {
        Set<Integer> tapNam = new LinkedHashSet<>();
        tapNam.add(namHienTai);
        tapNam.add(namChon);
        List<Integer> namTrongDb = thongKeRepository.findDanhSachNamGiaoDich(TinhTrangGiaoDich.THANH_CONG);
        if (namTrongDb != null) {
            for (Integer namItem : namTrongDb) {
                if (namItem != null) {
                    tapNam.add(namItem);
                }
            }
        }
        return tapNam.stream().sorted(Comparator.reverseOrder()).toList();
    }

    private List<ThongKeThangItemResponse> buildBieuDo12Thang(KhoangNgay caNam) {
        Map<Integer, Long> demTheoThang = new HashMap<>();
        List<ThongKeThangProjection> duLieu = thongKeRepository.countTheoThangTrongNam(
                TinhTrangGiaoDich.THANH_CONG, caNam.tuNgay(), caNam.denNgay());
        if (duLieu != null) {
            for (ThongKeThangProjection dong : duLieu) {
                if (dong.thang() != null) {
                    demTheoThang.put(dong.thang(), dong.soGiaoDichThanhCong());
                }
            }
        }
        List<ThongKeThangItemResponse> ketQua = new ArrayList<>(SO_THANG_TRONG_NAM);
        for (int thang = 1; thang <= SO_THANG_TRONG_NAM; thang++) {
            ketQua.add(new ThongKeThangItemResponse(thang, demTheoThang.getOrDefault(thang, 0L)));
        }
        return ketQua;
    }

    private static GiaoDichThongKeItemResponse toItemResponse(GiaoDichThongKeProjection p) {
        String maGd = (p.getMaGd() != null && !p.getMaGd().isBlank())
                ? p.getMaGd().trim()
                : (p.getId() != null ? MaHienThi.format(MaHienThi.GIAO_DICH, p.getId()) : "");
        ViTri viTri = parseViTri(p.getViTri());
        BigDecimal giaCa = macDinhKhong(p.getSoTien());
        BigDecimal tyLeHoaHong = macDinhKhong(p.getTyLeHoaHong());
        BigDecimal loiNhuan = p.getLoiNhuan() != null
                ? p.getLoiNhuan()
                : giaCa.multiply(tyLeHoaHong).divide(MOT_TRAM, 0, RoundingMode.HALF_UP);
        return new GiaoDichThongKeItemResponse(
                p.getId(),
                maGd,
                p.getNgayGd(),
                p.getBatDongSanId(),
                viTri,
                p.getDiaChi(),
                formatViTriBds(viTri, p.getDiaChi()),
                giaCa,
                tyLeHoaHong,
                loiNhuan);
    }

    private static ViTri parseViTri(String rawViTri) {
        if (rawViTri == null || rawViTri.isBlank()) {
            return null;
        }
        try {
            return ViTri.valueOf(rawViTri.trim());
        } catch (IllegalArgumentException e) {
            log.warn("Giá trị vị trí BĐS không hợp lệ trong lịch sử giao dịch: {}", rawViTri);
            return null;
        }
    }

    private static String trichXuatKhuVuc(String diaChi) {
        if (diaChi == null || diaChi.isBlank()) {
            return "";
        }
        List<String> phan = new ArrayList<>();
        for (String doan : diaChi.split(",")) {
            String daCat = doan.trim();
            if (!daCat.isEmpty()) {
                phan.add(daCat);
            }
        }
        if (phan.isEmpty()) {
            return "";
        }
        if (phan.size() >= 2) {
            for (int i = phan.size() - 2; i >= 0; i--) {
                String ketQuaTienTo = layTenTuTienTo(phan.get(i));
                if (ketQuaTienTo != null) {
                    return ketQuaTienTo;
                }
            }
            if (phan.size() >= 3) {
                return phan.get(phan.size() - 2);
            }
            return phan.get(0);
        }
        String donLe = layTenTuTienTo(phan.get(0));
        return donLe != null ? donLe : phan.get(0);
    }

    private static String layTenTuTienTo(String doan) {
        Matcher matcher = TIEN_TO_HANH_CHINH.matcher(doan);
        if (!matcher.matches()) {
            return null;
        }
        String phanSau = matcher.group(1).trim();
        if (CHI_SO.matcher(phanSau).matches()) {
            return "Quận " + phanSau;
        }
        return phanSau;
    }

    private static int validateNam(Integer nam, int namHienTai) {
        if (nam == null) {
            return namHienTai;
        }
        if (nam < NAM_TOI_THIEU || nam > NAM_TOI_DA) {
            throw BadRequestException.fieldError("nam", "Năm thống kê phải từ 2000 đến 2100");
        }
        return nam;
    }

    private static void validateThang(Integer thang) {
        if (thang != null && (thang < 1 || thang > SO_THANG_TRONG_NAM)) {
            throw BadRequestException.fieldError("thang", "Tháng thống kê phải từ 1 đến 12");
        }
    }

    private static Pageable taoPageable(int page, int size) {
        if (page < 0) {
            throw BadRequestException.fieldError("page", "Số trang phải lớn hơn hoặc bằng 0");
        }
        if (size < 1 || size > SIZE_TOI_DA) {
            throw BadRequestException.fieldError("size", "Kích thước trang phải từ 1 đến 100");
        }
        return PageRequest.of(page, size);
    }

    private static KhoangNgay xacDinhKhoangNgay(int nam, Integer thang) {
        if (thang == null) {
            return new KhoangNgay(LocalDate.of(nam, 1, 1), LocalDate.of(nam + 1, 1, 1));
        }
        LocalDate dauThang = LocalDate.of(nam, thang, 1);
        return new KhoangNgay(dauThang, dauThang.plusMonths(1));
    }

    private static KhoangNgay xacDinhKyTruoc(int nam, Integer thang) {
        if (thang == null) {
            return xacDinhKhoangNgay(nam - 1, null);
        }
        LocalDate dauThangTruoc = LocalDate.of(nam, thang, 1).minusMonths(1);
        return xacDinhKhoangNgay(dauThangTruoc.getYear(), dauThangTruoc.getMonthValue());
    }

    static Double tinhPhanTram(BigDecimal hienTai, BigDecimal truoc) {
        if (truoc.signum() == 0) {
            return null;
        }
        return hienTai.subtract(truoc).multiply(MOT_TRAM).divide(truoc, 1, RoundingMode.HALF_UP).doubleValue();
    }

    private static BigDecimal macDinhKhong(BigDecimal giaTri) {
        return giaTri != null ? giaTri : BigDecimal.ZERO;
    }

    private static BigDecimal tinhTong(
            List<GiaoDichThongKeItemResponse> danhSach,
            Function<GiaoDichThongKeItemResponse, BigDecimal> layGiaTri) {
        BigDecimal tong = BigDecimal.ZERO;
        for (GiaoDichThongKeItemResponse dong : danhSach) {
            tong = tong.add(macDinhKhong(layGiaTri.apply(dong)));
        }
        return tong;
    }

    private record KhoangNgay(LocalDate tuNgay, LocalDate denNgay) {
    }
}
