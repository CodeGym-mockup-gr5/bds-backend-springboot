package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.dto.GoiYGiaoDichRequest;
import com.codegym.bds_backend.giaodich.dto.GoiYGiaoDichResponse;
import com.codegym.bds_backend.giaodich.dto.GoiYGiaoDichResponse.BatDongSanGoiY;
import com.codegym.bds_backend.giaodich.dto.GoiYGiaoDichResponse.NhuCauGoiY;
import com.codegym.bds_backend.giaodich.dto.KhachHangTomTatResponse;
import com.codegym.bds_backend.goiy.ChamDiemGoiY;
import com.codegym.bds_backend.goiy.DuLieuBdsChamDiem;
import com.codegym.bds_backend.goiy.DuLieuNhuCauChamDiem;
import com.codegym.bds_backend.goiy.GoiYBatDongSanSpecifications;
import com.codegym.bds_backend.goiy.KetQuaChamDiem;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SRS 5.8.5 transaction suggestions: buyer demand and property pairs across the whole system. Reuses the
 * shared scoring of S2-23 (GoiYBatDongSanSpecifications prefilter and ChamDiemGoiY), so the pairs and their
 * scores match the per-demand suggestions; no new scoring is written here.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GoiYGiaoDichService {

    static final int DEFAULT_PAGE_SIZE = 10;
    /** Pairs already being handled or already sold together are not suggested again. */
    static final List<TinhTrangGiaoDich> TINH_TRANG_DA_CO_GIAO_DICH =
            List.of(TinhTrangGiaoDich.DANG_XU_LY, TinhTrangGiaoDich.THANH_CONG);

    /** Highest score first, then the most recently posted property, like the per-demand suggestions. */
    private static final Comparator<CapDaChamDiem> THU_TU_GOI_Y = Comparator
            .comparingInt((CapDaChamDiem cap) -> cap.ketQua().diemPhuHop()).reversed()
            .thenComparing((CapDaChamDiem cap) -> cap.bds().getNgayDang(),
                    Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing((CapDaChamDiem cap) -> cap.bds().getId(), Comparator.reverseOrder())
            .thenComparing((CapDaChamDiem cap) -> cap.nhuCau().getId());

    private final GiaoDichService giaoDichService;
    private final GiaoDichRepository giaoDichRepository;
    private final BatDongSanRepository batDongSanRepository;

    public PageResponse<GoiYGiaoDichResponse> findGoiYGiaoDich(GoiYGiaoDichRequest request) {
        giaoDichService.xacThucNguoiDungNoiBo();
        int diemToiThieu = request.diemToiThieu() == null ? ChamDiemGoiY.DIEM_TOI_THIEU : request.diemToiThieu();
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? DEFAULT_PAGE_SIZE : request.size();

        Set<CapMuaBan> daCoGiaoDich =
                new HashSet<>(giaoDichRepository.findCapMuaBanTheoTinhTrang(TINH_TRANG_DA_CO_GIAO_DICH));
        List<NhuCau> nhuCauDaDuyet = giaoDichRepository.findNhuCauTheoTrangThai(TrangThaiNhuCau.DA_DUYET);
        List<CapDaChamDiem> goiY = new ArrayList<>();
        for (NhuCau nhuCau : nhuCauDaDuyet) {
            // The prefilter keeps only properties of the demand's type, so other types can be skipped early.
            if (request.loaiBds() != null && nhuCau.getLoaiBds() != request.loaiBds()) {
                continue;
            }
            DuLieuNhuCauChamDiem duLieuNhuCau = DuLieuNhuCauChamDiem.from(nhuCau);
            List<BatDongSan> ungVien = batDongSanRepository.findAll(
                    GoiYBatDongSanSpecifications.filterBatDongSanSoBo(nhuCau));
            for (BatDongSan bds : ungVien) {
                if (request.viTri() != null && bds.getViTri() != request.viTri()) {
                    continue;
                }
                if (daCoGiaoDich.contains(new CapMuaBan(nhuCau.getKhachHang().getId(), bds.getId()))) {
                    continue;
                }
                ChamDiemGoiY.scoreBatDongSan(duLieuNhuCau, DuLieuBdsChamDiem.from(bds))
                        .filter(ketQua -> ketQua.diemPhuHop() >= diemToiThieu)
                        .ifPresent(ketQua -> goiY.add(new CapDaChamDiem(nhuCau, bds, ketQua)));
            }
        }
        goiY.sort(THU_TU_GOI_Y);
        log.info("Gợi ý giao dịch: {} nhu cầu đã duyệt, {} cặp đạt từ {} điểm", nhuCauDaDuyet.size(),
                goiY.size(), diemToiThieu);

        // In-memory paging, like the matching demands of a property (NhuCauPhuHopBdsService).
        int from = Math.min(page * size, goiY.size());
        int to = Math.min(from + size, goiY.size());
        List<GoiYGiaoDichResponse> trang = goiY.subList(from, to).stream().map(GoiYGiaoDichService::toResponse)
                .toList();
        return PageResponse.of(new PageImpl<>(trang, PageRequest.of(page, size), goiY.size()));
    }

    private static GoiYGiaoDichResponse toResponse(CapDaChamDiem cap) {
        NhuCau nhuCau = cap.nhuCau();
        BatDongSan bds = cap.bds();
        return new GoiYGiaoDichResponse(
                new NhuCauGoiY(nhuCau.getId(), nhuCau.getMaNc(), khachHang(nhuCau.getKhachHang())),
                new BatDongSanGoiY(bds.getId(), bds.getMaBds(), bds.getLoaiBds(), bds.getViTri(), bds.getDiaChi(),
                        bds.getGia(), bds.getDienTich(), khachHang(bds.getKhachHang())),
                cap.ketQua().diemPhuHop(),
                cap.ketQua().lyDo());
    }

    private static KhachHangTomTatResponse khachHang(KhachHang khachHang) {
        return khachHang == null ? null
                : new KhachHangTomTatResponse(khachHang.getId(), khachHang.getMaKh(), khachHang.getHoTen());
    }

    private record CapDaChamDiem(NhuCau nhuCau, BatDongSan bds, KetQuaChamDiem ketQua) {
    }
}
