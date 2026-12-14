package com.codegym.bds_backend.hoithoai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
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
class HoiThoaiControllerIntegrationTest {
    private static final String URL = "/api/v1/hoi-thoai";
    private static final String URL_TIN_NHAN = "/api/v1/hoi-thoai/{id}/tin-nhan";
    private static final String ROLE_NHAN_VIEN = "ROLE_NHAN_VIEN";
    private static final String ROLE_KHACH_HANG = "ROLE_KHACH_HANG";

    @Autowired
    private EntityManager entityManager;

    private MockMvc mockMvc;
    private TaiKhoan taiKhoanChu;
    private TaiKhoan taiKhoanKhach;
    private TaiKhoan taiKhoanKhachKhac;
    private TaiKhoan taiKhoanNhanVien;
    private NhanVien nhanVien;
    private BatDongSan bds;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        KhachHang chu = khachHang("0900000981");
        taiKhoanChu = taiKhoan(chu);
        taiKhoanKhach = taiKhoan(khachHang("0900000982"));
        taiKhoanKhachKhac = taiKhoan(khachHang("0900000983"));
        nhanVien = nhanVien("THT-901", "0900000984");
        taiKhoanNhanVien = taiKhoan(nhanVien);
        bds = bds(chu);
        entityManager.flush();
    }

    @Test
    void luongChatTuVan_khachHoiNhanVienTraLoi() throws Exception {
        Long id = taoHoiThoai(taiKhoanKhach);
        assertEquals(id, taoHoiThoai(taiKhoanKhach));

        guiTin(taiKhoanKhach, id, "{\"noiDung\": \"  Căn này còn không ạ?  \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.noiDung", is("Căn này còn không ạ?")))
                .andExpect(jsonPath("$.data.laNoiBo", is(false)))
                .andExpect(jsonPath("$.data.cuaToi", is(true)));

        String hoiThoaiCuaToi = "$.data.content[?(@.id == " + id + ")]";
        mockMvc.perform(get(URL).param("size", "100").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(hoiThoaiCuaToi + ".soChuaDoc", contains(1)))
                .andExpect(jsonPath(hoiThoaiCuaToi + ".khachHang.id",
                        contains(taiKhoanKhach.getKhachHang().getId().intValue())))
                .andExpect(jsonPath(hoiThoaiCuaToi + ".chuSoHuu.id",
                        contains(taiKhoanChu.getKhachHang().getId().intValue())))
                .andExpect(jsonPath(hoiThoaiCuaToi + ".tinNhanCuoi", contains("Căn này còn không ạ?")));
        mockMvc.perform(get(URL).with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].chuSoHuu", nullValue()))
                .andExpect(jsonPath("$.data.content[0].khachHang", nullValue()))
                .andExpect(jsonPath("$.data.content[0].soChuaDoc", is(0)));

        guiTin(taiKhoanNhanVien, id, "{\"noiDung\": \"Dạ còn ạ\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.laNoiBo", is(true)))
                .andExpect(jsonPath("$.data.tenNguoiGui", is(nhanVien.getHoTen())));
        mockMvc.perform(get(URL).with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(jsonPath("$.data.content[0].nhanVienPhuTrach.id", is(nhanVien.getId().intValue())))
                .andExpect(jsonPath("$.data.content[0].soChuaDoc", is(1)));
        mockMvc.perform(get(URL + "/chua-doc").with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(jsonPath("$.data.soChuaDoc", is(1)));

        mockMvc.perform(get(URL_TIN_NHAN, id).with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(2)))
                .andExpect(jsonPath("$.data.content[0].noiDung", is("Dạ còn ạ")))
                .andExpect(jsonPath("$.data.content[0].cuaToi", is(false)))
                .andExpect(jsonPath("$.data.content[1].cuaToi", is(true)));

        mockMvc.perform(patch(URL + "/{id}/da-doc", id).with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(status().isOk());
        mockMvc.perform(get(URL + "/chua-doc").with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(jsonPath("$.data.soChuaDoc", is(0)));
        mockMvc.perform(patch(URL + "/{id}/da-doc", id).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk());
        mockMvc.perform(get(URL).param("size", "100").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(jsonPath(hoiThoaiCuaToi + ".soChuaDoc", contains(0)));
    }

    @Test
    void khachKhac_khongTruyCapDuocHoiThoai_tra404() throws Exception {
        Long id = taoHoiThoai(taiKhoanKhach);

        mockMvc.perform(get(URL_TIN_NHAN, id).with(dangNhap(taiKhoanKhachKhac, ROLE_KHACH_HANG)))
                .andExpect(status().isNotFound());
        guiTin(taiKhoanKhachKhac, id, "{\"noiDung\": \"Xin chào\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void bdsDaXoaMem_anKhoiDanhSachVaTra404() throws Exception {
        Long id = taoHoiThoai(taiKhoanKhach);
        guiTin(taiKhoanNhanVien, id, "{\"noiDung\": \"Chào anh\"}").andExpect(status().isCreated());
        entityManager.flush();
        entityManager.clear();
        entityManager.remove(entityManager.find(BatDongSan.class, bds.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL).with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(0)));
        mockMvc.perform(get(URL).param("size", "100").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.id == " + id + ")]", hasSize(0)));
        mockMvc.perform(get(URL + "/chua-doc").with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(jsonPath("$.data.soChuaDoc", is(0)));
        mockMvc.perform(get(URL_TIN_NHAN, id).with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG)))
                .andExpect(status().isNotFound());
        guiTin(taiKhoanNhanVien, id, "{\"noiDung\": \"Xin chào\"}")
                .andExpect(status().isNotFound());
        mockMvc.perform(patch(URL + "/{id}/da-doc", id).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void chuBds_tuTaoHoiThoai_tra400TheoTruong() throws Exception {
        mockMvc.perform(post(URL).with(dangNhap(taiKhoanChu, ROLE_KHACH_HANG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"batDongSanId\": " + bds.getId() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("batDongSanId")))
                .andExpect(jsonPath("$.errors[0].message", is("Đây là bất động sản của bạn")));
    }

    @Test
    void noiDungRong_tra400TheoTruong() throws Exception {
        Long id = taoHoiThoai(taiKhoanKhach);

        guiTin(taiKhoanKhach, id, "{\"noiDung\": \"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("noiDung")));
    }

    @Test
    void nhanVien_khongDuocMoHoiThoai_tra403() throws Exception {
        mockMvc.perform(post(URL).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"batDongSanId\": " + bds.getId() + "}"))
                .andExpect(status().isForbidden());
    }

    private Long taoHoiThoai(TaiKhoan taiKhoan) throws Exception {
        String body = mockMvc.perform(post(URL).with(dangNhap(taiKhoan, ROLE_KHACH_HANG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"batDongSanId\": " + bds.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batDongSan.id", is(bds.getId().intValue())))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return ((Number) JsonPath.read(body, "$.data.id")).longValue();
    }

    private ResultActions guiTin(TaiKhoan taiKhoan, Long id, String json)
            throws Exception {
        String role = taiKhoan.getNhanVien() != null ? ROLE_NHAN_VIEN : ROLE_KHACH_HANG;
        return mockMvc.perform(post(URL_TIN_NHAN, id).with(dangNhap(taiKhoan, role))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private BatDongSan bds(KhachHang chuSoHuu) {
        BatDongSan moi = new BatDongSan();
        moi.setKhachHang(chuSoHuu);
        moi.setLoaiBds(LoaiBds.CAN_HO);
        moi.setDiaChi("Căn hộ kiểm thử chat");
        moi.setViTri(ViTri.NGOAI_O);
        moi.setHuong(Huong.DONG);
        moi.setDienTich(new BigDecimal("80"));
        moi.setGia(new BigDecimal("2000000000"));
        moi.setNgayDang(LocalDate.now());
        entityManager.persist(moi);
        return moi;
    }

    private KhachHang khachHang(String soDienThoai) {
        KhachHang kh = new KhachHang();
        kh.setHoTen("Khách Kiểm Thử " + soDienThoai);
        kh.setLaKhBan(true);
        kh.setSoDienThoai(soDienThoai);
        kh.setEmail(soDienThoai + "@kiemthu.local");
        entityManager.persist(kh);
        return kh;
    }

    private NhanVien nhanVien(String maNv, String soDienThoai) {
        NhanVien nv = new NhanVien();
        nv.setMaNv(maNv);
        nv.setHoTen("Kiểm Thử " + maNv);
        nv.setNgaySinh(LocalDate.of(1990, 1, 1));
        nv.setGioiTinh(GioiTinh.NAM);
        nv.setDiaChi("Hà Nội");
        nv.setSoDienThoai(soDienThoai);
        nv.setEmail(maNv.toLowerCase() + "@kiemthu.local");
        nv.setChucVu("NHAN_VIEN");
        entityManager.persist(nv);
        return nv;
    }

    private TaiKhoan taiKhoan(KhachHang khachHang) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap("kh" + khachHang.getSoDienThoai());
        taiKhoan.setKhachHang(khachHang);
        entityManager.persist(taiKhoan);
        return taiKhoan;
    }

    private TaiKhoan taiKhoan(NhanVien nv) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap(nv.getMaNv().toLowerCase());
        taiKhoan.setNhanVien(nv);
        entityManager.persist(taiKhoan);
        return taiKhoan;
    }

    private static RequestPostProcessor dangNhap(TaiKhoan taiKhoan, String role) {
        JwtPrincipal principal = new JwtPrincipal(taiKhoan.getId(), taiKhoan.getTenDangNhap(), List.of(role));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(role))));
    }
}
