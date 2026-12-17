package com.codegym.bds_backend.goiy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.config.KafkaConfig;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.NhuCauRepository;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import com.codegym.bds_backend.thongbao.ThongBaoService;
import com.codegym.bds_backend.thongbao.dto.ThongBaoCuaToiResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoPublicResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoResponse;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "app.kafka.enabled=true")
@EmbeddedKafka(partitions = 3, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class BdsMoiKafkaIntegrationTest {
    private static final String TIEN_TO = "ITK";
    private static final String TEN_DANG_NHAP_A = "itkafka_a";
    private static final String TEN_DANG_NHAP_B = "itkafka_b";
    private static final BigDecimal DIEN_TICH = new BigDecimal("6543.20");
    private static final long GIA = 6_543_000_000L;
    private static final Duration CHO_TOI_DA = Duration.ofSeconds(30);
    private static final Duration KHONG_DOI_TRONG = Duration.ofSeconds(4);

    @Autowired
    private KhachHangRepository khachHangRepository;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private NhuCauRepository nhuCauRepository;

    @Autowired
    private BatDongSanRepository batDongSanRepository;

    @Autowired
    private GoiYDaThongBaoRepository goiYDaThongBaoRepository;

    @Autowired
    private ThongBaoService thongBaoService;

    @Autowired
    private ThongBaoGoiYService thongBaoGoiYService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private KafkaTemplate<Object, Object> kafkaTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private KhachHang chuSoHuu;
    private Long taiKhoanAId;
    private Long taiKhoanBId;
    private Long nhuCauCungViTriId;

    @BeforeEach
    void setUp() {
        xoaDuLieuKiemThu();
        transactionTemplate.executeWithoutResult(trangThai -> {
            chuSoHuu = khachHangRepository.save(khachHang("CHU", "0965430001"));
            KhachHang khachA = khachHangRepository.save(khachHang("A", "0965430002"));
            KhachHang khachB = khachHangRepository.save(khachHang("B", "0965430003"));
            taiKhoanAId = taiKhoanRepository.save(taiKhoan(TEN_DANG_NHAP_A, khachA)).getId();
            taiKhoanBId = taiKhoanRepository.save(taiKhoan(TEN_DANG_NHAP_B, khachB)).getId();
            nhuCauRepository.save(nhuCau("NC-A-KHAC-VI-TRI", khachA, LoaiBds.DAT, ViTri.TRUNG_TAM));
            nhuCauCungViTriId = nhuCauRepository.save(nhuCau("NC-A", khachA, LoaiBds.DAT, ViTri.NGOAI_O)).getId();
            nhuCauRepository.save(nhuCau("NC-B", khachB, LoaiBds.NHA_O, ViTri.NGOAI_O));
        });
    }

    @AfterEach
    void tearDown() {
        xoaDuLieuKiemThu();
    }

    @Test
    void shouldGuiDungMotThongBaoCaNhanChoKhachCoNhuCauKhopVaKhongGuiLai() {
        Long bdsId = taoBdsVaPhatSuKien("BDS-KHOP", LoaiBds.DAT);

        await().atMost(CHO_TOI_DA).until(() -> soThongBao(taiKhoanAId) == 1);
        ThongBaoCuaToiResponse thongBao = thongBaoCuaToi(taiKhoanAId).get(0);
        assertThat(thongBao.tenThongBao()).isEqualTo("Có BĐS mới phù hợp với nhu cầu ITK-NC-A");
        assertThat(thongBao.noiDung()).isEqualTo("ITK-BDS-KHOP – 100/100 điểm");
        assertThat(thongBao.duongDan()).isEqualTo("/nhu-cau-cua-toi/" + nhuCauCungViTriId + "/goi-y");
        assertThat(goiYDaThongBaoRepository.countByBatDongSanId(bdsId)).isEqualTo(2);
        assertThat(soThongBao(taiKhoanBId)).isZero();

        BdsMoiEvent suKien = new BdsMoiEvent(bdsId, LyDoBdsMoi.MOI);
        kafkaTemplate.send(KafkaConfig.TOPIC_BDS_MOI, String.valueOf(bdsId), suKien);
        kafkaTemplate.send(KafkaConfig.TOPIC_BDS_MOI, String.valueOf(bdsId), suKien);
        assertThat(thongBaoGoiYService.sendThongBaoBdsPhuHop(suKien)).isZero();
        await().during(KHONG_DOI_TRONG).atMost(KHONG_DOI_TRONG.plusSeconds(2))
                .until(() -> soThongBao(taiKhoanAId) == 1);
    }

    @Test
    void shouldKhongHienThongBaoCaNhanOTrangChuVaQuanLyThongBao() {
        taoBdsVaPhatSuKien("BDS-AN", LoaiBds.DAT);
        await().atMost(CHO_TOI_DA).until(() -> soThongBao(taiKhoanAId) == 1);
        Long thongBaoId = thongBaoCuaToi(taiKhoanAId).get(0).thongBaoId();

        List<Long> trangChu = thongBaoService.findTopThongBaoMoiNhat(50).stream()
                .map(ThongBaoPublicResponse::id)
                .toList();
        List<Long> quanLy = thongBaoService.findThongBao(PageRequest.of(0, 100)).content().stream()
                .map(ThongBaoResponse::id)
                .toList();
        assertThat(trangChu).doesNotContain(thongBaoId);
        assertThat(quanLy).doesNotContain(thongBaoId);
        assertThrows(NotFoundException.class, () -> thongBaoService.findThongBaoById(thongBaoId));
    }

    @Test
    void shouldKhongGuiThongBaoKhiBdsKhongPhuHop() {
        Long bdsId = taoBdsVaPhatSuKien("BDS-LECH", LoaiBds.CAN_HO);

        await().during(KHONG_DOI_TRONG).atMost(KHONG_DOI_TRONG.plusSeconds(2))
                .until(() -> soThongBao(taiKhoanAId) == 0 && soThongBao(taiKhoanBId) == 0);
        assertThat(thongBaoGoiYService.sendThongBaoBdsPhuHop(new BdsMoiEvent(bdsId, LyDoBdsMoi.MOI))).isZero();
        assertThat(goiYDaThongBaoRepository.countByBatDongSanId(bdsId)).isZero();
    }

    private Long taoBdsVaPhatSuKien(String hauTo, LoaiBds loaiBds) {
        return transactionTemplate.execute(trangThai -> {
            Long bdsId = batDongSanRepository.save(batDongSan(hauTo, loaiBds)).getId();
            eventPublisher.publishEvent(new BdsMoiEvent(bdsId, LyDoBdsMoi.MOI));
            return bdsId;
        });
    }

    private List<ThongBaoCuaToiResponse> thongBaoCuaToi(Long taiKhoanId) {
        return thongBaoService.findThongBaoCuaToi(taiKhoanId, false, PageRequest.of(0, 10)).content();
    }

    private long soThongBao(Long taiKhoanId) {
        return thongBaoService.findThongBaoCuaToi(taiKhoanId, false, PageRequest.of(0, 10)).totalElements();
    }

    private void xoaDuLieuKiemThu() {
        jdbcTemplate.update("DELETE tbnd FROM thong_bao_nguoi_dung tbnd "
                + "JOIN tai_khoan tk ON tk.id = tbnd.tai_khoan_id WHERE tk.ten_dang_nhap LIKE 'itkafka!_%' ESCAPE '!'");
        jdbcTemplate.update("DELETE FROM thong_bao WHERE loai = 'CA_NHAN' AND noi_dung LIKE 'ITK-%'");
        jdbcTemplate.update("DELETE g FROM goi_y_da_thong_bao g "
                + "JOIN bat_dong_san b ON b.id = g.bat_dong_san_id WHERE b.ma_bds LIKE 'ITK-%'");
        jdbcTemplate.update("DELETE FROM bat_dong_san WHERE ma_bds LIKE 'ITK-%'");
        jdbcTemplate.update("DELETE FROM nhu_cau WHERE ma_nc LIKE 'ITK-%'");
        jdbcTemplate.update("DELETE FROM tai_khoan WHERE ten_dang_nhap LIKE 'itkafka!_%' ESCAPE '!'");
        jdbcTemplate.update("DELETE FROM khach_hang WHERE ma_kh LIKE 'ITK-%'");
    }

    private static KhachHang khachHang(String hauTo, String soDienThoai) {
        KhachHang khachHang = new KhachHang();
        khachHang.setMaKh(TIEN_TO + "-KH-" + hauTo);
        khachHang.setHoTen("Khách Kafka " + hauTo);
        khachHang.setLaKhMua(true);
        khachHang.setLaKhBan(true);
        khachHang.setSoDienThoai(soDienThoai);
        khachHang.setEmail("itkafka." + hauTo.toLowerCase() + "@kiemthu.local");
        return khachHang;
    }

    private static TaiKhoan taiKhoan(String tenDangNhap, KhachHang khachHang) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap(tenDangNhap);
        taiKhoan.setKhachHang(khachHang);
        return taiKhoan;
    }

    private static NhuCau nhuCau(String hauTo, KhachHang khachHang, LoaiBds loaiBds, ViTri viTri) {
        NhuCau nhuCau = new NhuCau();
        nhuCau.setMaNc(TIEN_TO + "-" + hauTo);
        nhuCau.setKhachHang(khachHang);
        nhuCau.setLoaiBds(loaiBds);
        nhuCau.setViTri(viTri);
        nhuCau.setDienTichMin(DIEN_TICH);
        nhuCau.setDienTichMax(DIEN_TICH);
        nhuCau.setGiaMin(GIA);
        nhuCau.setGiaMax(GIA);
        nhuCau.setTrangThai(TrangThaiNhuCau.DA_DUYET);
        return nhuCau;
    }

    private BatDongSan batDongSan(String hauTo, LoaiBds loaiBds) {
        BatDongSan bds = new BatDongSan();
        bds.setMaBds(TIEN_TO + "-" + hauTo);
        bds.setKhachHang(chuSoHuu);
        bds.setLoaiBds(loaiBds);
        bds.setDiaChi("Địa chỉ Kafka " + hauTo);
        bds.setViTri(ViTri.NGOAI_O);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(DIEN_TICH);
        bds.setGia(BigDecimal.valueOf(GIA));
        bds.setTinhTrang(TinhTrangBds.CO_SAN);
        bds.setNgayDang(LocalDate.now());
        return bds;
    }
}
