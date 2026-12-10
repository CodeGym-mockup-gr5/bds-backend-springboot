package com.codegym.bds_backend.duan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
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
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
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
import java.time.LocalDateTime;
import java.util.List;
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

@SpringBootTest(properties = "app.cloudinary.cloud-name=bds-cloud")
@Transactional
class DuAnControllerIntegrationTest {
    private static final String URL = "/api/v1/du-an";
    private static final String URL_ID = "/api/v1/du-an/{id}";
    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final String ROLE_NHAN_VIEN = "ROLE_NHAN_VIEN";
    private static final String ROLE_KHACH_HANG = "ROLE_KHACH_HANG";
    private static final String URL_BDS = "/api/v1/bat-dong-san";
    private static final String URL_BDS_ID = "/api/v1/bat-dong-san/{id}";
    private static final String ANH_1 = "https://res.cloudinary.com/bds-cloud/image/upload/du-an/a1.jpg";
    private static final String ANH_2 = "https://res.cloudinary.com/bds-cloud/image/upload/du-an/a2.jpg";

    @Autowired
    private EntityManager entityManager;

    private MockMvc mockMvc;
    private TaiKhoan taiKhoanAdmin;
    private TaiKhoan taiKhoanNhanVien;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        taiKhoanAdmin = taiKhoan(nhanVien("TDA-901", "0900000971", true));
        taiKhoanNhanVien = taiKhoan(nhanVien("TDA-902", "0900000972", false));
        entityManager.flush();
    }

    @Test
    void postDuAn_sinhMaLocNoiDungGiuThuTuAnh() throws Exception {
        String noiDung = "<p>Giới thiệu</p><script>alert(1)</script><img src=\\\"https://evil.com/x.png\\\">";
        Long id = idCuaDuAnMoi(duAnJson("Dự án Kiểm Thử Một", noiDung, ANH_2, ANH_1));

        mockMvc.perform(get(URL_ID, id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maDuAn", is(String.format("DA%03d", id))))
                .andExpect(jsonPath("$.data.noiDung", is("<p>Giới thiệu</p>")))
                .andExpect(jsonPath("$.data.hinhAnh[0].duongDan", is(ANH_2)))
                .andExpect(jsonPath("$.data.hinhAnh[1].duongDan", is(ANH_1)))
                .andExpect(jsonPath("$.data.thongKe.soTinDangBan", is(0)))
                .andExpect(jsonPath("$.data.thongKe.giaMin", nullValue()));
    }

    @Test
    void postDuAn_tenTrungKhacHoaThuong_tra409TheoTruongTen() throws Exception {
        idCuaDuAnMoi(duAnJson("Dự án Kiểm Thử Hai", null));

        mockMvc.perform(taoDuAn(duAnJson("  dự án kiểm thử hai ", null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].field", is("ten")));
    }

    @Test
    void postDuAn_dienTichDenNhoHonTuHoacAnhNgoai_tra400TheoTruong() throws Exception {
        String khoangSai = duAnJson("Dự án Kiểm Thử Ba", null)
                .replace("\"dienTichDen\": 120", "\"dienTichDen\": 10");
        mockMvc.perform(taoDuAn(khoangSai))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("dienTichDen")));

        mockMvc.perform(taoDuAn(duAnJson("Dự án Kiểm Thử Ba", null, ANH_1, "https://evil.com/a.jpg")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("hinhAnh[1]")));
    }

    @Test
    void getDuAn_giaChiTinhBdsCoSanCuaChuSoHuuConHieuLuc() throws Exception {
        Long id = idCuaDuAnMoi(duAnJson("Dự án Kiểm Thử Bốn", null, ANH_1));
        DuAn duAn = entityManager.find(DuAn.class, id);
        KhachHang chuConHieuLuc = khachHang("0900000973", null);
        KhachHang chuDaXoa = khachHang("0900000974", LocalDateTime.now());
        bds(duAn, chuConHieuLuc, "2000000000", "100", TinhTrangBds.CO_SAN);
        bds(duAn, chuConHieuLuc, "3000000000", "50", TinhTrangBds.CO_SAN);
        bds(duAn, chuConHieuLuc, "100000000", "100", TinhTrangBds.DA_BAN);
        bds(duAn, chuDaXoa, "50000000", "100", TinhTrangBds.CO_SAN);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL).param("tuKhoa", "kiểm thử bốn"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].anhDaiDien", is(ANH_1)))
                .andExpect(jsonPath("$.data.content[0].giaMin", is(2000000000)))
                .andExpect(jsonPath("$.data.content[0].giaMax", is(3000000000L)));
        mockMvc.perform(get(URL_ID, id))
                .andExpect(jsonPath("$.data.thongKe.soTinDangBan", is(2)))
                .andExpect(jsonPath("$.data.thongKe.giaM2TrungBinh", is(40000000)));
        mockMvc.perform(get(URL_ID + "/bat-dong-san", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(2)))
                .andExpect(jsonPath("$.data.content[0].khachHangId", nullValue()));
        mockMvc.perform(get(URL_ID + "/bat-dong-san", id).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(jsonPath("$.data.content[0].khachHangId", is(chuConHieuLuc.getId().intValue())));
    }

    @Test
    void deleteDuAn_conTinDangBanTra409_hetTinThiXoaMem() throws Exception {
        Long id = idCuaDuAnMoi(duAnJson("Dự án Kiểm Thử Năm", null));
        BatDongSan dangBan = bds(entityManager.find(DuAn.class, id), khachHang("0900000975", null),
                "1000000000", "80", TinhTrangBds.CO_SAN);
        entityManager.flush();

        mockMvc.perform(delete(URL_ID, id).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Không thể xóa dự án vì còn 1 tin đang bán")));

        dangBan.setTinhTrang(TinhTrangBds.DA_BAN);
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(delete(URL_ID, id).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get(URL_ID, id)).andExpect(status().isNotFound());
        mockMvc.perform(get(URL_BDS_ID, dangBan.getId()).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duAn", nullValue()));
        assertNull(entityManager.find(BatDongSan.class, dangBan.getId()).getDuAn());
        mockMvc.perform(get(URL + "/lua-chon").with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", not(hasItem(id.intValue()))));
    }

    @Test
    void putDuAnCuaBds_adminGanRoiGo_chiTietBdsCoDuAn() throws Exception {
        Long duAnId = idCuaDuAnMoi(duAnJson("Dự án Kiểm Thử Tám", null));
        BatDongSan bds = bds(null, khachHang("0900000976", null), "1500000000", "70", TinhTrangBds.CO_SAN);
        entityManager.flush();

        mockMvc.perform(ganDuAn(bds.getId(), String.valueOf(duAnId), taiKhoanAdmin, ROLE_ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", is(bds.getId().intValue())))
                .andExpect(jsonPath("$.data.duAn.id", is(duAnId.intValue())))
                .andExpect(jsonPath("$.data.duAn.ten", is("Dự án Kiểm Thử Tám")));
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get(URL_BDS_ID, bds.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duAn.id", is(duAnId.intValue())))
                .andExpect(jsonPath("$.data.duAn.ten", is("Dự án Kiểm Thử Tám")));
        mockMvc.perform(get(URL_ID, duAnId))
                .andExpect(jsonPath("$.data.thongKe.soTinDangBan", is(1)));

        mockMvc.perform(ganDuAn(bds.getId(), "null", taiKhoanAdmin, ROLE_ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.duAn", nullValue()));
        entityManager.flush();
        entityManager.clear();
        assertNull(entityManager.find(BatDongSan.class, bds.getId()).getDuAn());
    }

    @Test
    void putDuAnCuaBds_khongPhaiAdminTra403_duAnDaXoaTra400_bdsKhongCoTra404() throws Exception {
        Long duAnId = idCuaDuAnMoi(duAnJson("Dự án Kiểm Thử Chín", null));
        KhachHang chu = khachHang("0900000977", null);
        BatDongSan bds = bds(null, chu, "1500000000", "70", TinhTrangBds.CO_SAN);
        TaiKhoan taiKhoanKhach = taiKhoan(chu);
        entityManager.flush();

        mockMvc.perform(ganDuAn(bds.getId(), String.valueOf(duAnId), taiKhoanNhanVien, ROLE_NHAN_VIEN))
                .andExpect(status().isForbidden());
        mockMvc.perform(ganDuAn(bds.getId(), String.valueOf(duAnId), taiKhoanKhach, ROLE_KHACH_HANG))
                .andExpect(status().isForbidden());
        mockMvc.perform(ganDuAn(bds.getId(), String.valueOf(duAnId), taiKhoanNhanVien, ROLE_ADMIN))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete(URL_ID, duAnId).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk());
        mockMvc.perform(ganDuAn(bds.getId(), String.valueOf(duAnId), taiKhoanAdmin, ROLE_ADMIN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("duAnId")));
        mockMvc.perform(ganDuAn(Long.MAX_VALUE, "null", taiKhoanAdmin, ROLE_ADMIN))
                .andExpect(status().isNotFound());
    }

    @Test
    void postBatDongSan_adminGuiDuAnIdThiLuu_khachGuiDuAnIdTra403() throws Exception {
        Long duAnId = idCuaDuAnMoi(duAnJson("Dự án Kiểm Thử Mười", null));
        KhachHang chu = khachHang("0900000978", null);
        chu.setSoCccd("001090000978");
        TaiKhoan taiKhoanKhach = taiKhoan(chu);
        entityManager.flush();

        String body = mockMvc.perform(post(URL_BDS).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dangTinJson(chu.getId(), duAnId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        Long bdsId = ((Number) JsonPath.read(body, "$.data.id")).longValue();
        entityManager.flush();
        entityManager.clear();
        assertEquals(duAnId, entityManager.find(BatDongSan.class, bdsId).getDuAn().getId());

        mockMvc.perform(post(URL_BDS).with(dangNhap(taiKhoanKhach, ROLE_KHACH_HANG))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dangTinJson(null, duAnId)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(URL_BDS).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dangTinJson(chu.getId(), Long.MAX_VALUE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("duAnId")));
    }

    @Test
    void putDuAn_thayAnhVaGiuMa() throws Exception {
        Long id = idCuaDuAnMoi(duAnJson("Dự án Kiểm Thử Sáu", null, ANH_1, ANH_2));

        mockMvc.perform(put(URL_ID, id).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duAnJson("Dự án Kiểm Thử Sáu Mới", null, ANH_2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ten", is("Dự án Kiểm Thử Sáu Mới")))
                .andExpect(jsonPath("$.data.maDuAn", matchesPattern("^DA\\d{3,}$")))
                .andExpect(jsonPath("$.data.hinhAnh.length()", is(1)))
                .andExpect(jsonPath("$.data.hinhAnh[0].duongDan", is(ANH_2)));
    }

    @Test
    void apiAdmin_nhanVienHoacTokenAdminNhungDbKhongPhaiAdmin_tra403() throws Exception {
        mockMvc.perform(get(URL + "/lua-chon").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(URL + "/lua-chon"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(URL).with(dangNhap(taiKhoanNhanVien, ROLE_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duAnJson("Dự án Kiểm Thử Bảy", null)))
                .andExpect(status().isForbidden());
    }

    private Long idCuaDuAnMoi(String json) throws Exception {
        String body = mockMvc.perform(taoDuAn(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return ((Number) JsonPath.read(body, "$.data.id")).longValue();
    }

    private RequestBuilder ganDuAn(Long bdsId, String duAnId, TaiKhoan taiKhoan, String role) {
        return put(URL_BDS_ID + "/du-an", bdsId).with(dangNhap(taiKhoan, role))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"duAnId\": " + duAnId + "}");
    }

    private static String dangTinJson(Long khachHangId, Long duAnId) {
        return """
                {
                  "khachHangId": %s,
                  "loaiBds": "NHA_O",
                  "diaChi": "Số 1 đường Kiểm Thử, Hà Nội",
                  "viTri": "NGOAI_O",
                  "huong": "DONG",
                  "dienTich": 80,
                  "gia": 2000000000,
                  "danhSachHinhAnh": [{"duongDan": "%s", "thuTu": 1}],
                  "duAnId": %d
                }
                """.formatted(khachHangId, ANH_1, duAnId);
    }

    private RequestBuilder taoDuAn(String json) {
        return post(URL).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }

    private static String duAnJson(String ten, String noiDung, String... hinhAnh) {
        String danhSachAnh = String.join(",", java.util.Arrays.stream(hinhAnh).map(a -> "\"" + a + "\"").toList());
        return """
                {
                  "ten": "%s",
                  "loaiHinh": "CHUNG_CU",
                  "chuDauTu": "Công ty Kiểm Thử",
                  "diaChi": "Thủ Đức, TP.HCM",
                  "viTri": "NGOAI_O",
                  "tinhTrang": "DANG_MO_BAN",
                  "namBanGiao": 2027,
                  "dienTichTu": 50,
                  "dienTichDen": 120,
                  "noiDung": %s,
                  "hinhAnh": [%s]
                }
                """.formatted(ten, noiDung == null ? "null" : "\"" + noiDung + "\"", danhSachAnh);
    }

    private BatDongSan bds(DuAn duAn, KhachHang chuSoHuu, String gia, String dienTich, TinhTrangBds tinhTrang) {
        BatDongSan bds = new BatDongSan();
        bds.setDuAn(duAn);
        bds.setKhachHang(chuSoHuu);
        bds.setLoaiBds(LoaiBds.CAN_HO);
        bds.setDiaChi("Căn hộ kiểm thử");
        bds.setViTri(ViTri.NGOAI_O);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(new BigDecimal(dienTich));
        bds.setGia(new BigDecimal(gia));
        bds.setTinhTrang(tinhTrang);
        bds.setNgayDang(LocalDate.now());
        entityManager.persist(bds);
        return bds;
    }

    private KhachHang khachHang(String soDienThoai, LocalDateTime deletedAt) {
        KhachHang kh = new KhachHang();
        kh.setHoTen("Khách Kiểm Thử " + soDienThoai);
        kh.setLaKhBan(true);
        kh.setNgaySinh(LocalDate.of(1990, 1, 1));
        kh.setGioiTinh(GioiTinh.NAM);
        kh.setDiaChi("Hà Nội");
        kh.setSoDienThoai(soDienThoai);
        kh.setEmail(soDienThoai + "@kiemthu.local");
        kh.setDeletedAt(deletedAt);
        entityManager.persist(kh);
        return kh;
    }

    private NhanVien nhanVien(String maNv, String soDienThoai, boolean laAdmin) {
        NhanVien nv = new NhanVien();
        nv.setMaNv(maNv);
        nv.setHoTen("Kiểm Thử " + maNv);
        nv.setNgaySinh(LocalDate.of(1990, 1, 1));
        nv.setGioiTinh(GioiTinh.NAM);
        nv.setDiaChi("Hà Nội");
        nv.setSoDienThoai(soDienThoai);
        nv.setEmail(maNv.toLowerCase() + "@kiemthu.local");
        nv.setChucVu("NHAN_VIEN");
        nv.setLaAdmin(laAdmin);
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
