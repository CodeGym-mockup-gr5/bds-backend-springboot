package com.codegym.bds_backend.nhucau;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class NhuCauKhachHangDeleteIntegrationTest {
    private static final String URL_CUA_TOI = "/api/v1/khach-hang/me/nhu-cau";
    private static final String URL_XOA = "/api/v1/khach-hang/me/nhu-cau/{nhuCauId}";

    @Autowired
    private KhachHangRepository khachHangRepository;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private NhuCauRepository nhuCauRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldXoaMemNhuCauVaAnKhoiDanhSachKhiKhachTuXoa() throws Exception {
        String hauTo = UUID.randomUUID().toString().substring(0, 8);
        KhachHang khachHang = khachHangRepository.saveAndFlush(taoKhachHang(hauTo));
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap("kh-xoa-" + hauTo);
        taiKhoan.setKhachHang(khachHang);
        taiKhoan = taiKhoanRepository.saveAndFlush(taiKhoan);

        NhuCau nhuCauCanXoa = nhuCauRepository.saveAndFlush(taoNhuCau(khachHang, TrangThaiNhuCau.CHO_DUYET));
        NhuCau nhuCauConLai = nhuCauRepository.saveAndFlush(taoNhuCau(khachHang, TrangThaiNhuCau.DA_DUYET));
        Long idCanXoa = nhuCauCanXoa.getId();
        Long idConLai = nhuCauConLai.getId();
        RequestPostProcessor khachDangNhap = dangNhapKhach(taiKhoan);

        mockMvc.perform(get(URL_CUA_TOI).with(khachDangNhap))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(2)));

        mockMvc.perform(delete(URL_XOA, idCanXoa).with(khachDangNhap))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Xóa nhu cầu thành công")));

        nhuCauRepository.flush();
        assertFalse(nhuCauRepository.findById(idCanXoa).isPresent());
        LocalDateTime deletedAt = jdbcTemplate.queryForObject(
                "SELECT deleted_at FROM nhu_cau WHERE id = ?", LocalDateTime.class, idCanXoa);
        assertNotNull(deletedAt);

        mockMvc.perform(get(URL_CUA_TOI).with(khachDangNhap))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].id", is(idConLai.intValue())));
    }

    private static KhachHang taoKhachHang(String hauTo) {
        KhachHang khachHang = new KhachHang();
        khachHang.setHoTen("Khách xóa nhu cầu " + hauTo);
        khachHang.setLaKhMua(true);
        khachHang.setSoDienThoai("0" + String.format("%09d", ThreadLocalRandom.current().nextInt(1_000_000_000)));
        return khachHang;
    }

    private static NhuCau taoNhuCau(KhachHang khachHang, TrangThaiNhuCau trangThai) {
        NhuCau nhuCau = new NhuCau();
        nhuCau.setKhachHang(khachHang);
        nhuCau.setLoaiBds(LoaiBds.NHA_O);
        nhuCau.setViTri(ViTri.TRUNG_TAM);
        nhuCau.setDienTichMin(new BigDecimal("60"));
        nhuCau.setDienTichMax(new BigDecimal("90"));
        nhuCau.setGiaMin(3_000_000_000L);
        nhuCau.setGiaMax(5_000_000_000L);
        nhuCau.setTrangThai(trangThai);
        return nhuCau;
    }

    private static RequestPostProcessor dangNhapKhach(TaiKhoan taiKhoan) {
        List<String> vaiTro = List.of("ROLE_KHACH_HANG");
        JwtPrincipal principal = new JwtPrincipal(taiKhoan.getId(), taiKhoan.getTenDangNhap(), vaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, vaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
