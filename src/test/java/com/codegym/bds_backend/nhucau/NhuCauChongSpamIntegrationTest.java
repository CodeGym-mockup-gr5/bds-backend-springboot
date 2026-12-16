package com.codegym.bds_backend.nhucau;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class NhuCauChongSpamIntegrationTest {
    private static final String URL_CUA_TOI = "/api/v1/khach-hang/me/nhu-cau";
    private static final String URL_SUA_XOA = "/api/v1/khach-hang/me/nhu-cau/{nhuCauId}";
    private static final String URL_TAO_HO = "/api/v1/khach-hang/{id}/nhu-cau";
    private static final String URL_TU_CHOI = "/api/v1/nhu-cau/{id}/tu-choi";

    @Autowired
    private KhachHangRepository khachHangRepository;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private NhuCauRepository nhuCauRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;
    private KhachHang khachHang;
    private RequestPostProcessor khachDangNhap;
    private RequestPostProcessor nhanVienDangNhap;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String hauTo = UUID.randomUUID().toString().substring(0, 8);

        khachHang = new KhachHang();
        khachHang.setHoTen("Khách chống spam " + hauTo);
        khachHang.setLaKhMua(true);
        khachHang.setSoDienThoai(soDienThoaiNgauNhien());
        khachHang = khachHangRepository.saveAndFlush(khachHang);
        TaiKhoan tkKhach = new TaiKhoan();
        tkKhach.setTenDangNhap("kh-spam-" + hauTo);
        tkKhach.setKhachHang(khachHang);
        tkKhach = taiKhoanRepository.saveAndFlush(tkKhach);
        khachDangNhap = dangNhap(tkKhach, "ROLE_KHACH_HANG");

        NhanVien nhanVien = new NhanVien();
        nhanVien.setHoTen("Nhân viên chống spam");
        nhanVien.setNgaySinh(LocalDate.of(1995, 1, 1));
        nhanVien.setGioiTinh(GioiTinh.NU);
        nhanVien.setDiaChi("Địa chỉ kiểm thử");
        nhanVien.setSoDienThoai(soDienThoaiNgauNhien());
        nhanVien.setEmail("nv-spam-" + hauTo + "@kiemthu.local");
        nhanVien.setChucVu("NHAN_VIEN");
        entityManager.persist(nhanVien);
        TaiKhoan tkNhanVien = new TaiKhoan();
        tkNhanVien.setTenDangNhap("nv-spam-" + hauTo);
        tkNhanVien.setNhanVien(nhanVien);
        tkNhanVien = taiKhoanRepository.saveAndFlush(tkNhanVien);
        nhanVienDangNhap = dangNhap(tkNhanVien, "ROLE_NHAN_VIEN");
    }

    @Test
    void shouldTaoNhuCauDaDuyetKhiKhachTao() throws Exception {
        taoCuaToi(60).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.trangThai", is("DA_DUYET")));

        NhuCau daLuu = nhuCauRepository.findAll().stream()
                .filter(n -> n.getKhachHang().getId().equals(khachHang.getId()))
                .findFirst().orElseThrow();
        assertNotNull(daLuu.getCreatedAt());
    }

    @Test
    void shouldChanNhuCauThu6DangHoatDong() throws Exception {
        for (int i = 0; i < 5; i++) {
            luuNhuCau(10 + i, i % 2 == 0 ? TrangThaiNhuCau.DA_DUYET : TrangThaiNhuCau.CHO_DUYET);
        }
        luuNhuCau(20, TrangThaiNhuCau.TU_CHOI);

        taoCuaToi(60).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message",
                        is("Bạn đã có 5 nhu cầu đang hoạt động. Vui lòng xóa bớt trước khi thêm mới")));
    }

    @Test
    void shouldChanLanTaoThu4TrongNgayKeCaDaXoa() throws Exception {
        taoCuaToi(60).andExpect(status().isCreated());
        taoCuaToi(61).andExpect(status().isCreated());
        Long idThu3 = docId(taoCuaToi(62).andExpect(status().isCreated()));
        mockMvc.perform(delete(URL_SUA_XOA, idThu3).with(khachDangNhap)).andExpect(status().isOk());

        taoCuaToi(63).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Bạn chỉ được tạo tối đa 3 nhu cầu mỗi ngày")));
    }

    @Test
    void shouldChanTaoNhuCauTrung() throws Exception {
        luuNhuCau(60, TrangThaiNhuCau.DA_DUYET);

        mockMvc.perform(post(URL_CUA_TOI).with(khachDangNhap)
                        .contentType(MediaType.APPLICATION_JSON).content(body("60.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Bạn đã có nhu cầu giống hệt")));
    }

    @Test
    void shouldChanSuaGuiLaiTrungNhuCauKhac() throws Exception {
        luuNhuCau(60, TrangThaiNhuCau.DA_DUYET);
        NhuCau biTuChoi = luuNhuCau(70, TrangThaiNhuCau.TU_CHOI);

        mockMvc.perform(put(URL_SUA_XOA, biTuChoi.getId()).with(khachDangNhap)
                        .contentType(MediaType.APPLICATION_JSON).content(body("60")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Bạn đã có nhu cầu giống hệt")));
    }

    @Test
    void shouldChoNhanVienTaoHoKhongGioiHan() throws Exception {
        for (int i = 0; i < 6; i++) {
            mockMvc.perform(post(URL_TAO_HO, khachHang.getId()).with(nhanVienDangNhap)
                            .contentType(MediaType.APPLICATION_JSON).content(body(String.valueOf(60 + i))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.trangThai", is("DA_DUYET")));
        }
    }

    @Test
    void shouldChoNhanVienTuChoiNhuCauDaDuyet() throws Exception {
        NhuCau daDuyet = luuNhuCau(60, TrangThaiNhuCau.DA_DUYET);

        mockMvc.perform(put(URL_TU_CHOI, daDuyet.getId()).with(nhanVienDangNhap)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lyDo\":\"Nhu cầu ảo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai", is("TU_CHOI")))
                .andExpect(jsonPath("$.data.lyDoTuChoi", is("Nhu cầu ảo")));
    }

    @Test
    void shouldChuyenDaDuyetKhiKhachSuaNhuCauBiTuChoi() throws Exception {
        NhuCau biTuChoi = luuNhuCau(60, TrangThaiNhuCau.TU_CHOI);
        biTuChoi.setLyDoTuChoi("Thiếu thông tin");
        nhuCauRepository.saveAndFlush(biTuChoi);

        mockMvc.perform(put(URL_SUA_XOA, biTuChoi.getId()).with(khachDangNhap)
                        .contentType(MediaType.APPLICATION_JSON).content(body("65")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trangThai", is("DA_DUYET")));

        NhuCau sauKhiSua = nhuCauRepository.findById(biTuChoi.getId()).orElseThrow();
        assertEquals(TrangThaiNhuCau.DA_DUYET, sauKhiSua.getTrangThai());
        assertNull(sauKhiSua.getLyDoTuChoi());
    }

    private ResultActions taoCuaToi(int dienTichMin) throws Exception {
        return mockMvc.perform(post(URL_CUA_TOI).with(khachDangNhap)
                .contentType(MediaType.APPLICATION_JSON).content(body(String.valueOf(dienTichMin))));
    }

    private static Long docId(ResultActions ketQua) throws Exception {
        String json = ketQua.andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.data.id")).longValue();
    }

    private static String body(String dienTichMin) {
        return """
                {"loaiBds":"NHA_O","viTri":"TRUNG_TAM","dienTichMin":%s,"dienTichMax":200,
                 "giaMin":3000000000,"giaMax":5000000000,"ghiChu":"Kiểm thử"}
                """.formatted(dienTichMin);
    }

    private NhuCau luuNhuCau(int dienTichMin, TrangThaiNhuCau trangThai) {
        NhuCau nhuCau = new NhuCau();
        nhuCau.setKhachHang(khachHang);
        nhuCau.setLoaiBds(LoaiBds.NHA_O);
        nhuCau.setViTri(ViTri.TRUNG_TAM);
        nhuCau.setDienTichMin(new BigDecimal(dienTichMin));
        nhuCau.setDienTichMax(new BigDecimal("200"));
        nhuCau.setGiaMin(3_000_000_000L);
        nhuCau.setGiaMax(5_000_000_000L);
        nhuCau.setTrangThai(trangThai);
        return nhuCauRepository.saveAndFlush(nhuCau);
    }

    private static String soDienThoaiNgauNhien() {
        return "0" + String.format("%09d", ThreadLocalRandom.current().nextInt(1_000_000_000));
    }

    private static RequestPostProcessor dangNhap(TaiKhoan taiKhoan, String vaiTro) {
        JwtPrincipal principal = new JwtPrincipal(taiKhoan.getId(), taiKhoan.getTenDangNhap(), List.of(vaiTro));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(vaiTro))));
    }
}
