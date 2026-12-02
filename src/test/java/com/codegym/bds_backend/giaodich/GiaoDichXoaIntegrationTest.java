package com.codegym.bds_backend.giaodich;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import com.codegym.bds_backend.nhanvien.ChucVu;
import com.codegym.bds_backend.nhanvien.NhanVien;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Delete button on the transaction list: the coTheXoa flag on each row and DELETE /api/v1/giao-dich/{id}.
 * Each test creates its own data (codes prefixed with "T") and rolls it back.
 * Staff member A signs in through a real account so the service can tell which transactions are theirs.
 */
@SpringBootTest
@Transactional
class GiaoDichXoaIntegrationTest {

    private static final String URL = "/api/v1/giao-dich/{id}";
    private static final String LIST_URL = "/api/v1/giao-dich";
    private static final String ROLE_NHAN_VIEN = "ROLE_NHAN_VIEN";
    private static final String ROLE_KHACH_HANG = "ROLE_KHACH_HANG";
    private static final long ID_KHONG_TON_TAI = Long.MAX_VALUE;

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private TaiKhoan taiKhoanA;
    private Long gdCuaA;
    private Long gdCuaB;
    private Long gdThanhCong;
    private Long gdThatBai;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        NhanVien nhanVienA = persistNhanVien("TNV-921", "Nhân Viên A", "0900000921", "tnv921@kiemthu.local");
        NhanVien nhanVienB = persistNhanVien("TNV-922", "Nhân Viên B", "0900000922", "tnv922@kiemthu.local");
        taiKhoanA = new TaiKhoan();
        taiKhoanA.setTenDangNhap("tnv921");
        taiKhoanA.setNhanVien(nhanVienA);
        entityManager.persist(taiKhoanA);

        KhachHang benMua = persistKhachHang("TKH-921", "Người Mua Xóa", "0900000923");
        KhachHang benBan = persistKhachHang("TKH-922", "Người Bán Xóa", "0900000924");
        BatDongSan batDongSan = persistBatDongSan(benBan);

        gdCuaA = persistGiaoDich("TGD-921", nhanVienA, benMua, benBan, batDongSan, TinhTrangGiaoDich.DANG_XU_LY);
        gdCuaB = persistGiaoDich("TGD-922", nhanVienB, benMua, benBan, batDongSan, TinhTrangGiaoDich.DANG_XU_LY);
        gdThanhCong = persistGiaoDich("TGD-923", nhanVienA, benMua, benBan, batDongSan,
                TinhTrangGiaoDich.THANH_CONG);
        gdThatBai = persistGiaoDich("TGD-924", nhanVienA, benMua, benBan, batDongSan, TinhTrangGiaoDich.THAT_BAI);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldFlagOnlyOwnTransactionInProgressAsDeletableInListForStaff() throws Exception {
        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-92").with(nhanVienA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(4)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-921')].coTheXoa", contains(true)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-922')].coTheXoa", contains(false)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-923')].coTheXoa", contains(false)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-924')].coTheXoa", contains(false)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldFlagEveryTransactionExceptSuccessfulAsDeletableInListForAdmin() throws Exception {
        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-92"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-922')].coTheXoa", contains(true)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-923')].coTheXoa", contains(false)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-924')].coTheXoa", contains(true)));
    }

    @Test
    void shouldReturnUnauthorizedWhenGuestDeletes() throws Exception {
        mockMvc.perform(delete(URL, gdCuaA))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerDeletes() throws Exception {
        mockMvc.perform(delete(URL, gdCuaA).with(khachHang()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldSoftDeleteWhenStaffDeletesOwnTransactionInProgress() throws Exception {
        mockMvc.perform(delete(URL, gdCuaA).with(nhanVienA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is(GiaoDichController.MSG_XOA_THANH_CONG)));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-921").with(nhanVienA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(0)));
        mockMvc.perform(delete(URL, gdCuaA).with(nhanVienA()))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnForbiddenWhenStaffDeletesAnotherStaffTransaction() throws Exception {
        mockMvc.perform(delete(URL, gdCuaB).with(nhanVienA()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_CO_QUYEN_XOA)));
    }

    @Test
    void shouldReturnForbiddenWhenStaffDeletesOwnFinishedTransaction() throws Exception {
        mockMvc.perform(delete(URL, gdThatBai).with(nhanVienA()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnConflictWhenDeletingSuccessfulTransaction() throws Exception {
        mockMvc.perform(delete(URL, gdThanhCong))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_XOA_THANH_CONG)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldDeleteFailedTransactionWhenAdmin() throws Exception {
        mockMvc.perform(delete(URL, gdThatBai))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is(GiaoDichController.MSG_XOA_THANH_CONG)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnNotFoundWhenDeletingMissingTransaction() throws Exception {
        mockMvc.perform(delete(URL, ID_KHONG_TON_TAI))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_TIM_THAY)));
    }

    private RequestPostProcessor nhanVienA() {
        JwtPrincipal principal = new JwtPrincipal(taiKhoanA.getId(), "tnv921", List.of(ROLE_NHAN_VIEN));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(ROLE_NHAN_VIEN))));
    }

    private static RequestPostProcessor khachHang() {
        JwtPrincipal principal = new JwtPrincipal(201L, "kh201", List.of(ROLE_KHACH_HANG));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(ROLE_KHACH_HANG))));
    }

    private NhanVien persistNhanVien(String maNv, String hoTen, String soDienThoai, String email) {
        NhanVien nv = new NhanVien();
        nv.setMaNv(maNv);
        nv.setHoTen(hoTen);
        nv.setNgaySinh(LocalDate.of(1995, 1, 1));
        nv.setGioiTinh(GioiTinh.NU);
        nv.setDiaChi("Địa chỉ kiểm thử");
        nv.setSoDienThoai(soDienThoai);
        nv.setEmail(email);
        nv.setChucVu(ChucVu.NHAN_VIEN);
        entityManager.persist(nv);
        return nv;
    }

    private KhachHang persistKhachHang(String maKh, String hoTen, String soDienThoai) {
        KhachHang kh = new KhachHang();
        kh.setMaKh(maKh);
        kh.setHoTen(hoTen);
        kh.setLaKhMua(true);
        kh.setLaKhBan(true);
        kh.setSoDienThoai(soDienThoai);
        entityManager.persist(kh);
        return kh;
    }

    private BatDongSan persistBatDongSan(KhachHang chuSoHuu) {
        BatDongSan bds = new BatDongSan();
        bds.setMaBds("TBDS-921");
        bds.setKhachHang(chuSoHuu);
        bds.setLoaiBds(LoaiBds.NHA_O);
        bds.setDiaChi("Địa chỉ BĐS xóa");
        bds.setViTri(ViTri.TRUNG_TAM);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(new BigDecimal("80"));
        bds.setGia(new BigDecimal("2000000000"));
        bds.setNgayDang(LocalDate.of(2099, 1, 1));
        entityManager.persist(bds);
        return bds;
    }

    private Long persistGiaoDich(String maGd, NhanVien nhanVien, KhachHang benMua, KhachHang benBan,
            BatDongSan batDongSan, TinhTrangGiaoDich tinhTrang) {
        GiaoDich gd = new GiaoDich();
        gd.setMaGd(maGd);
        gd.setMoTa("Mô tả " + maGd);
        gd.setNhanVien(nhanVien);
        gd.setKhMua(benMua);
        gd.setKhBan(benBan);
        gd.setBatDongSan(batDongSan);
        gd.setSoTien(new BigDecimal("2000000000"));
        gd.setNgayGd(LocalDate.of(2099, 3, 1));
        gd.setTyLeHoaHong(new BigDecimal("1.50"));
        gd.setTinhTrang(tinhTrang);
        entityManager.persist(gd);
        return gd.getId();
    }
}
