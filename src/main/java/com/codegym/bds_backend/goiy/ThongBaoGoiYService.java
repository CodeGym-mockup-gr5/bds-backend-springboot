package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.NhuCauPhuHopBdsSpecification;
import com.codegym.bds_backend.nhucau.NhuCauRepository;
import com.codegym.bds_backend.thongbao.ThongBaoService;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ThongBaoGoiYService {
    static final int SO_NHU_CAU_TOI_DA = 200;

    private final BatDongSanRepository batDongSanRepository;
    private final NhuCauRepository nhuCauRepository;
    private final GoiYDaThongBaoRepository goiYDaThongBaoRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final ThongBaoService thongBaoService;

    @Transactional
    public int sendThongBaoBdsPhuHop(BdsMoiEvent event) {
        Optional<BatDongSan> timThay = batDongSanRepository.findById(event.batDongSanId())
                .filter(bds -> bds.getTinhTrang() == TinhTrangBds.CO_SAN);
        if (timThay.isEmpty()) {
            log.info("Bỏ qua gợi ý cho BĐS id={} lyDo={}: không còn có sẵn hoặc đã xóa",
                    event.batDongSanId(), event.lyDo());
            return 0;
        }
        BatDongSan bds = timThay.get();
        DuLieuBdsChamDiem duLieuBds = DuLieuBdsChamDiem.from(bds);
        List<NhuCauDatDiem> phuHop = nhuCauRepository
                .findAll(NhuCauPhuHopBdsSpecification.filterNhuCauPhuHopSoBo(bds)).stream()
                .flatMap(nhuCau -> ChamDiemGoiY.scoreBatDongSan(DuLieuNhuCauChamDiem.from(nhuCau), duLieuBds)
                        .map(ketQua -> new NhuCauDatDiem(nhuCau, ketQua.diemPhuHop()))
                        .stream())
                .sorted(Comparator.comparingInt(NhuCauDatDiem::diem).reversed()
                        .thenComparing(item -> item.nhuCau().getId()))
                .limit(SO_NHU_CAU_TOI_DA)
                .toList();

        Set<Long> khachDaThongBao = new HashSet<>(goiYDaThongBaoRepository.findKhachHangIdDaThongBao(bds.getId()));
        Map<Long, List<NhuCauDatDiem>> theoKhachHang = phuHop.stream().collect(Collectors.groupingBy(
                item -> item.nhuCau().getKhachHang().getId(), LinkedHashMap::new, Collectors.toList()));
        int soThongBao = 0;
        for (Map.Entry<Long, List<NhuCauDatDiem>> nhom : theoKhachHang.entrySet()) {
            if (khachDaThongBao.contains(nhom.getKey())) {
                continue;
            }
            goiYDaThongBaoRepository.saveAll(nhom.getValue().stream()
                    .map(item -> new GoiYDaThongBao(item.nhuCau().getId(), bds.getId()))
                    .toList());
            NhuCauDatDiem caoNhat = nhom.getValue().get(0);
            boolean daGui = taiKhoanRepository.findByKhachHangId(nhom.getKey())
                    .map(taiKhoan -> {
                        thongBaoService.createThongBaoCaNhan(taiKhoan,
                                "Có BĐS mới phù hợp với nhu cầu " + caoNhat.nhuCau().getMaNc(),
                                bds.getMaBds() + " – " + caoNhat.diem() + "/100 điểm",
                                "/nhu-cau-cua-toi/" + caoNhat.nhuCau().getId() + "/goi-y");
                        return true;
                    })
                    .orElse(false);
            if (daGui) {
                soThongBao++;
            }
        }
        log.info("Gợi ý BĐS id={} lyDo={}: {} nhu cầu phù hợp, gửi {} thông báo",
                bds.getId(), event.lyDo(), phuHop.size(), soThongBao);
        return soThongBao;
    }

    private record NhuCauDatDiem(NhuCau nhuCau, int diem) {
    }
}
