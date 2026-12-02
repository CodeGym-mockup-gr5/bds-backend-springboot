package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanMapper;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.HinhAnhBds;
import com.codegym.bds_backend.batdongsan.HinhAnhBdsRepository;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.goiy.dto.GoiYBatDongSanResponse;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.NhuCauRepository;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoiYBatDongSanService {
    static final int SO_GOI_Y_TOI_DA = 10;
    static final String MSG_KHONG_TIM_THAY_NHU_CAU = "Không tìm thấy nhu cầu";
    static final String MSG_KHONG_CO_QUYEN = "Bạn chỉ được xem gợi ý cho nhu cầu của chính mình";
    static final String MSG_CHUA_DUYET = "Nhu cầu chưa được duyệt";

    private static final Comparator<BdsDaChamDiem> THU_TU_GOI_Y = Comparator
            .comparingInt((BdsDaChamDiem item) -> item.ketQua().diemPhuHop()).reversed()
            .thenComparing((BdsDaChamDiem item) -> item.bds().getNgayDang(),
                    Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing((BdsDaChamDiem item) -> item.bds().getId(), Comparator.reverseOrder());

    private final NhuCauRepository nhuCauRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final KhachHangRepository khachHangRepository;
    private final BatDongSanRepository batDongSanRepository;
    private final HinhAnhBdsRepository hinhAnhBdsRepository;
    private final BatDongSanMapper batDongSanMapper;

    @Transactional(readOnly = true)
    public List<GoiYBatDongSanResponse> findGoiYBatDongSan(Long taiKhoanId, Long nhuCauId) {
        TaiKhoan taiKhoan = findTaiKhoanHopLe(taiKhoanId);
        NhuCau nhuCau = nhuCauRepository.findById(nhuCauId)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY_NHU_CAU));
        if (!khachHangRepository.existsById(nhuCau.getKhachHang().getId())) {
            throw new NotFoundException(MSG_KHONG_TIM_THAY_NHU_CAU);
        }
        boolean laNoiBo = taiKhoan.getNhanVien() != null;
        kiemTraQuyenXemGoiY(taiKhoan, laNoiBo, nhuCau);
        if (nhuCau.getTrangThai() != TrangThaiNhuCau.DA_DUYET) {
            throw new BusinessException(MSG_CHUA_DUYET);
        }

        List<BatDongSan> ungVien = batDongSanRepository.findAll(
                GoiYBatDongSanSpecifications.filterBatDongSanSoBo(nhuCau));
        DuLieuNhuCauChamDiem duLieuNhuCau = toDuLieuChamDiem(nhuCau);
        List<BdsDaChamDiem> goiY = ungVien.stream()
                .map(bds -> ChamDiemGoiY.scoreBatDongSan(duLieuNhuCau, toDuLieuChamDiem(bds))
                        .map(ketQua -> new BdsDaChamDiem(bds, ketQua)))
                .flatMap(Optional::stream)
                .sorted(THU_TU_GOI_Y)
                .limit(SO_GOI_Y_TOI_DA)
                .toList();
        log.info("Gợi ý cho nhu cầu {}: lọc sơ bộ {} BĐS, trả về {} BĐS",
                nhuCau.getMaNc(), ungVien.size(), goiY.size());

        Map<Long, String> anhDaiDien = findAnhDaiDien(goiY.stream().map(BdsDaChamDiem::bds).toList());
        Long khachHangDangNhapId = laNoiBo ? null : taiKhoan.getKhachHang().getId();
        return goiY.stream()
                .map(item -> new GoiYBatDongSanResponse(
                        batDongSanMapper.toListItemResponse(item.bds(), anhDaiDien.get(item.bds().getId()),
                                canViewChuSoHuu(item.bds(), laNoiBo, khachHangDangNhapId), laNoiBo),
                        item.ketQua().diemPhuHop(),
                        item.ketQua().lyDo()))
                .toList();
    }

    private TaiKhoan findTaiKhoanHopLe(Long taiKhoanId) {
        return taiKhoanRepository
                .findWithChuSoHuuById(taiKhoanId)
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));
    }

    private static void kiemTraQuyenXemGoiY(TaiKhoan taiKhoan, boolean laNoiBo, NhuCau nhuCau) {
        if (laNoiBo) {
            return;
        }
        KhachHang khachHang = taiKhoan.getKhachHang();
        if (khachHang == null || !khachHang.getId().equals(nhuCau.getKhachHang().getId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_KHONG_CO_QUYEN);
        }
    }

    private static boolean canViewChuSoHuu(BatDongSan bds, boolean laNoiBo, Long khachHangDangNhapId) {
        return laNoiBo || (khachHangDangNhapId != null
                && bds.getKhachHang() != null
                && khachHangDangNhapId.equals(bds.getKhachHang().getId()));
    }

    private Map<Long, String> findAnhDaiDien(List<BatDongSan> danhSach) {
        if (danhSach.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = danhSach.stream().map(BatDongSan::getId).toList();
        Map<Long, String> result = new HashMap<>();
        for (HinhAnhBds hinhAnh : hinhAnhBdsRepository.findByBatDongSanIds(ids)) {
            result.putIfAbsent(hinhAnh.getBatDongSan().getId(), hinhAnh.getDuongDan());
        }
        return result;
    }

    private static DuLieuNhuCauChamDiem toDuLieuChamDiem(NhuCau nhuCau) {
        return new DuLieuNhuCauChamDiem(nhuCau.getViTri(), nhuCau.getDienTichMin(), nhuCau.getDienTichMax(),
                toBigDecimal(nhuCau.getGiaMin()), toBigDecimal(nhuCau.getGiaMax()));
    }

    private static DuLieuBdsChamDiem toDuLieuChamDiem(BatDongSan bds) {
        return new DuLieuBdsChamDiem(bds.getViTri(), bds.getDienTich(), bds.getGia());
    }

    private static BigDecimal toBigDecimal(Long giaTri) {
        return giaTri == null ? null : BigDecimal.valueOf(giaTri);
    }

    private record BdsDaChamDiem(BatDongSan bds, KetQuaChamDiem ketQua) {
    }
}
