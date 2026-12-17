package com.codegym.bds_backend.nhatky;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.codegym.bds_backend.auth.AuthService;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.auth.dto.ChangePasswordRequest;
import com.codegym.bds_backend.auth.dto.LoginRequest;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.GlobalExceptionHandler;
import com.codegym.bds_backend.common.util.LikeEscaper;
import com.codegym.bds_backend.config.KafkaConfig;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhatky.dto.NhatKyResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest(properties = "app.kafka.enabled=true")
@EmbeddedKafka(partitions = 3, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class NhatKyKafkaIntegrationTest {
    private static final Duration CHO_TOI_DA = Duration.ofSeconds(30);
    private static final Duration KHONG_DOI_TRONG = Duration.ofSeconds(4);

    @Autowired
    private AuthService authService;

    @Autowired
    private NhatKyHoatDongRepository nhatKyHoatDongRepository;

    @Autowired
    private KafkaTemplate<Object, Object> kafkaTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private GlobalExceptionHandler globalExceptionHandler;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private KhachHangRepository khachHangRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @AfterEach
    void tearDown() {
        jdbcTemplate.update("DELETE FROM nhat_ky_hoat_dong WHERE ten_dang_nhap LIKE 'itkafka!_%' ESCAPE '!' "
                + "OR mo_ta LIKE '%/itkafka-loi-%'");
        jdbcTemplate.update("DELETE FROM tai_khoan WHERE ten_dang_nhap LIKE 'itkafka!_%' ESCAPE '!'");
        jdbcTemplate.update("DELETE FROM khach_hang WHERE ma_kh = 'ITK-KH-DMK'");
    }

    @Test
    void shouldGhiNhatKyDangNhapThatBaiQuaKafka() {
        String tenDangNhap = "itkafka_" + UUID.randomUUID().toString().substring(0, 8);

        assertThrows(BusinessException.class, () -> authService.loginTaiKhoan(new LoginRequest(tenDangNhap, "sai")));

        await().atMost(CHO_TOI_DA)
                .until(() -> timTheoTuKhoa(HanhDongNhatKy.DANG_NHAP_THAT_BAI, tenDangNhap).size() == 1);
        NhatKyResponse nhatKy = timTheoTuKhoa(HanhDongNhatKy.DANG_NHAP_THAT_BAI, tenDangNhap).get(0);
        assertThat(nhatKy.taiKhoanId()).isNull();
        assertThat(nhatKy.tenDangNhap()).isEqualTo(tenDangNhap);
        assertThat(nhatKy.moTa()).isEqualTo("lyDo=KHONG_TON_TAI");
        assertThat(nhatKy.thoiDiem()).isNotNull();
    }

    @Test
    void shouldChiGhiMotDongKhiEventIdTrung() {
        String maKiemThu = UUID.randomUUID().toString();
        NhatKyEvent suKien = NhatKyEvent.of(HanhDongNhatKy.LOI_HE_THONG, null, "itkafka_trung", null,
                null, null, maKiemThu);

        kafkaTemplate.send(KafkaConfig.TOPIC_NHAT_KY, suKien.tenDangNhap(), suKien);
        kafkaTemplate.send(KafkaConfig.TOPIC_NHAT_KY, suKien.tenDangNhap(), suKien);

        await().atMost(CHO_TOI_DA).until(() -> nhatKyHoatDongRepository.existsByEventId(suKien.eventId()));
        await().during(KHONG_DOI_TRONG).atMost(KHONG_DOI_TRONG.plusSeconds(2))
                .until(() -> timTheoTuKhoa(HanhDongNhatKy.LOI_HE_THONG, maKiemThu).size() == 1);
    }

    @Test
    void shouldGhiDungMotDongLoiHeThongKhiLoi5xxNgoaiTransaction() {
        String duongDan = "/api/v1/itkafka-loi-" + UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", duongDan);

        globalExceptionHandler.handleUnexpected(new IllegalStateException("lỗi kiểm thử"), request);

        await().atMost(CHO_TOI_DA).until(() -> timTheoTuKhoa(HanhDongNhatKy.LOI_HE_THONG, duongDan).size() == 1);
        await().during(KHONG_DOI_TRONG).atMost(KHONG_DOI_TRONG.plusSeconds(2))
                .until(() -> timTheoTuKhoa(HanhDongNhatKy.LOI_HE_THONG, duongDan).size() == 1);
        assertThat(timTheoTuKhoa(HanhDongNhatKy.LOI_HE_THONG, duongDan).get(0).moTa())
                .isEqualTo("GET " + duongDan + " IllegalStateException");
    }

    @Test
    void shouldGhiNhatKyDoiMatKhauThatBaiKhiSaiMatKhauCu() {
        KhachHang khachHang = new KhachHang();
        khachHang.setMaKh("ITK-KH-DMK");
        khachHang.setHoTen("Khách đổi mật khẩu");
        khachHang.setLaKhMua(true);
        khachHang.setSoDienThoai("0965430009");
        khachHang.setEmail("itkafka.dmk@kiemthu.local");
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap("itkafka_dmk");
        taiKhoan.setMatKhauHash(passwordEncoder.encode("Dung@12345"));
        taiKhoan.setKhachHang(khachHangRepository.save(khachHang));
        Long taiKhoanId = taiKhoanRepository.save(taiKhoan).getId();

        assertThrows(BusinessException.class, () -> authService.changePasswordTaiKhoan(taiKhoanId,
                new ChangePasswordRequest("Sai@12345", "Moi@123456", "Moi@123456")));

        await().atMost(CHO_TOI_DA).until(() -> timTheoTuKhoa(HanhDongNhatKy.DOI_MAT_KHAU, "itkafka_dmk").size() == 1);
        NhatKyResponse nhatKy = timTheoTuKhoa(HanhDongNhatKy.DOI_MAT_KHAU, "itkafka_dmk").get(0);
        assertThat(nhatKy.taiKhoanId()).isEqualTo(taiKhoanId);
        assertThat(nhatKy.vaiTro()).isEqualTo("KHACH_HANG");
        assertThat(nhatKy.moTa()).isEqualTo("ketQua=THAT_BAI lyDo=SAI_MAT_KHAU_CU");
    }

    private List<NhatKyResponse> timTheoTuKhoa(HanhDongNhatKy hanhDong, String tuKhoa) {
        return nhatKyHoatDongRepository.findNhatKy(hanhDong, null, null, LikeEscaper.containsPattern(tuKhoa),
                        PageRequest.of(0, 10))
                .map(NhatKyResponse::fromEntity)
                .getContent();
    }
}
