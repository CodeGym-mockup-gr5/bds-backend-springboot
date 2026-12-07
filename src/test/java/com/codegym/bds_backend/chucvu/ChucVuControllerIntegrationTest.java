package com.codegym.bds_backend.chucvu;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class ChucVuControllerIntegrationTest {
    private static final String URL = "/api/v1/chuc-vu";
    private static final String URL_ID = "/api/v1/chuc-vu/{id}";
    private static final String URL_NHAN_VIEN = "/api/v1/nhan-vien";
    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final String ROLE_NHAN_VIEN = "ROLE_NHAN_VIEN";
    private static final Pattern MAU_CV = Pattern.compile("^CV(\\d{3,})$");

    @Autowired
    private EntityManager entityManager;

    private MockMvc mockMvc;
    private TaiKhoan taiKhoanAdmin;
    private TaiKhoan taiKhoanNhanVien;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        taiKhoanAdmin = taiKhoan(nhanVien("TCV-901", "0900000961", "NHAN_VIEN", true));
        taiKhoanNhanVien = taiKhoan(nhanVien("TCV-902", "0900000962", "NHAN_VIEN", false));
        entityManager.flush();
    }

    @Test
    void postChucVu_sinhMaTuTangRoiGetTraVeDanhSachTheoTen() throws Exception {
        long soTiepTheo = soCvLonNhat() + 1;

        mockMvc.perform(taoChucVu("Thực tập sinh kiểm thử"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.ma", is(String.format("CV%03d", soTiepTheo))))
                .andExpect(jsonPath("$.data.ten", is("Thực tập sinh kiểm thử")))
                .andExpect(jsonPath("$.data.soNhanVien", is(0)));
        mockMvc.perform(taoChucVu("  Cộng tác viên kiểm thử  "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.ma", is(String.format("CV%03d", soTiepTheo + 1))))
                .andExpect(jsonPath("$.data.ten", is("Cộng tác viên kiểm thử")));
        String maMoi = String.format("CV%03d", soTiepTheo);
        nhanVien("TCV-905", "0900000965", maMoi, false);
        nhanVien("TCV-906", "0900000966", maMoi, false);
        entityManager.flush();

        mockMvc.perform(get(URL).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].ten", hasItem("Thực tập sinh kiểm thử")))
                .andExpect(jsonPath("$.data[?(@.ma == '" + maMoi + "')].soNhanVien", hasItem(2)));
    }

    @Test
    void postChucVu_trungTenKhacHoaThuong_tra409TheoTruongTen() throws Exception {
        mockMvc.perform(taoChucVu("  kẾ toÁN "))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("ten")))
                .andExpect(jsonPath("$.errors[0].message", is("Tên chức vụ đã tồn tại")));
    }

    @Test
    void postChucVu_tenRong_tra400() throws Exception {
        mockMvc.perform(taoChucVu("   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("ten")));
    }

    @Test
    void putChucVu_suaTenKhongDoiMa() throws Exception {
        Long id = idCuaChucVuMoi("Tên cũ kiểm thử");
        String ma = maCuaChucVu(id);

        mockMvc.perform(put(URL_ID, id).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ten\":\"Tên mới kiểm thử\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ma", is(ma)))
                .andExpect(jsonPath("$.data.ten", is("Tên mới kiểm thử")));
    }

    @Test
    void putChucVu_khongTonTai_tra404() throws Exception {
        mockMvc.perform(put(URL_ID, Long.MAX_VALUE).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ten\":\"Bất kỳ\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteChucVu_xoaMemRoiGetKhongConVaNhanVienVanCoTenChucVu() throws Exception {
        Long id = idCuaChucVuMoi("Chức vụ sẽ xóa");
        String ma = maCuaChucVu(id);
        NhanVien nhanVien = nhanVien("TCV-903", "0900000963", ma, false);
        entityManager.flush();

        mockMvc.perform(delete(URL_ID, id).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].ma", not(hasItem(ma))));
        mockMvc.perform(delete(URL_ID, id).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(URL_NHAN_VIEN + "/{id}", nhanVien.getId()).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.chucVu", is(ma)))
                .andExpect(jsonPath("$.data.tenChucVu", is("Chức vụ sẽ xóa")));
    }

    @Test
    void postNhanVien_chucVuDaXoaHoacKhongTonTai_tra400TheoTruongChucVu() throws Exception {
        Long id = idCuaChucVuMoi("Chức vụ đã xóa kiểm thử");
        String ma = maCuaChucVu(id);
        mockMvc.perform(delete(URL_ID, id).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk());
        entityManager.flush();

        for (String maChucVu : List.of(ma, "KHONG_TON_TAI")) {
            mockMvc.perform(post(URL_NHAN_VIEN).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(nhanVienJson(maChucVu)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field", is("chucVu")))
                    .andExpect(jsonPath("$.errors[0].message", is("Chức vụ không hợp lệ")));
        }
    }

    @Test
    void getChucVu_nhanVienKhongPhaiAdmin_tra403() throws Exception {
        mockMvc.perform(get(URL).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
        mockMvc.perform(post(URL).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ten\":\"Không được tạo\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getChucVu_tokenCoRoleAdminNhungDbKhongPhaiAdmin_tra403() throws Exception {
        mockMvc.perform(get(URL).with(dangNhap(taiKhoanNhanVien, ROLE_ADMIN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
    }

    private RequestBuilder taoChucVu(String ten) {
        return post(URL).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"ten\":\"" + ten + "\"}");
    }

    private Long idCuaChucVuMoi(String ten) throws Exception {
        String body = mockMvc.perform(taoChucVu(ten))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return ((Number) JsonPath.read(body, "$.data.id")).longValue();
    }

    private String maCuaChucVu(Long id) {
        return entityManager.find(ChucVu.class, id).getMa();
    }

    private long soCvLonNhat() {
        List<?> danhSachMa = entityManager.createNativeQuery("SELECT ma FROM chuc_vu").getResultList();
        long lonNhat = 0;
        for (Object ma : danhSachMa) {
            Matcher matcher = MAU_CV.matcher(ma.toString());
            if (matcher.matches()) {
                lonNhat = Math.max(lonNhat, Long.parseLong(matcher.group(1)));
            }
        }
        return lonNhat;
    }

    private static String nhanVienJson(String chucVu) {
        return """
                {"hoTen":"Nhân Viên Kiểm Thử","ngaySinh":"1995-05-20","gioiTinh":"NAM","diaChi":"Hà Nội",
                "soDienThoai":"0900000964","email":"tcv904@kiemthu.local","chucVu":"%s"}
                """.formatted(chucVu);
    }

    private NhanVien nhanVien(String maNv, String soDienThoai, String chucVu, boolean laAdmin) {
        NhanVien nv = new NhanVien();
        nv.setMaNv(maNv);
        nv.setHoTen("Kiểm Thử " + maNv);
        nv.setNgaySinh(LocalDate.of(1990, 1, 1));
        nv.setGioiTinh(GioiTinh.NAM);
        nv.setDiaChi("Hà Nội");
        nv.setSoDienThoai(soDienThoai);
        nv.setEmail(maNv.toLowerCase() + "@kiemthu.local");
        nv.setChucVu(chucVu);
        nv.setLaAdmin(laAdmin);
        entityManager.persist(nv);
        return nv;
    }

    private TaiKhoan taiKhoan(NhanVien nhanVien) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap(nhanVien.getMaNv().toLowerCase());
        taiKhoan.setNhanVien(nhanVien);
        entityManager.persist(taiKhoan);
        return taiKhoan;
    }

    private static RequestPostProcessor dangNhap(TaiKhoan taiKhoan, String role) {
        JwtPrincipal principal = new JwtPrincipal(taiKhoan.getId(), taiKhoan.getTenDangNhap(), List.of(role));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(role))));
    }
}
