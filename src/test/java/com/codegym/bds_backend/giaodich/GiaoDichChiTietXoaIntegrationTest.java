package com.codegym.bds_backend.giaodich;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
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
 * SRS 5.8.2 detail and delete. Each test creates its own data (codes prefixed with "T") and rolls it back.
 * Staff member A signs in through a real account so the service can tell which transactions are theirs.
 */
@SpringBootTest
@Transactional
class GiaoDichChiTietXoaIntegrationTest {

    private static final String URL = "/api/v1/giao-dich/{id}";
    private static final String LIST_URL = "/api/v1/giao-dich";
    private static final String ROLE_NHAN_VIEN = "ROLE_NHAN_VIEN";
    private static final String ROLE_KHACH_HANG = "ROLE_KHACH_HANG";
    private static final long ID_KHONG_TON_TAI = Long.MAX_VALUE;

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private NhanVien nhanVienA;
    private TaiKhoan taiKhoanA;
    private Long gdCuaA;
    private Long gdCuaB;
    private Long gdThanhCong;
    private Long gdThatBai;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        nhanVienA = persistNhanVien("TNV-911", "Nhân Viên A", "0900000911", "tnv911@kiemthu.local");
        NhanVien nhanVienB = persistNhanVien("TNV-912", "Nhân Viên B", "0900000912", "tnv912@kiemthu.local");
        taiKhoanA = new TaiKhoan();
        taiKhoanA.setTenDangNhap("tnv911");
        taiKhoanA.setNhanVien(nhanVienA);
        entityManager.persist(taiKhoanA);

        KhachHang benMua = persistKhachHang("TKH-911", "Người Mua Chi Tiết", "0900000913");
        KhachHang benBan = persistKhachHang("TKH-912", "Người Bán Chi Tiết", "0900000914");
        BatDongSan batDongSan = persistBatDongSan(benBan);

        gdCuaA = persistGiaoDich("TGD-911", nhanVienA, benMua, benBan, batDongSan, TinhTrangGiaoDich.DANG_XU_LY);
        gdCuaB = persistGiaoDich("TGD-912", nhanVienB, benMua, benBan, batDongSan, TinhTrangGiaoDich.DANG_XU_LY);
        gdThanhCong = persistGiaoDich("TGD-913", nhanVienA, benMua, benBan, batDongSan,
                TinhTrangGiaoDich.THANH_CONG);
        gdThatBai = persistGiaoDich("TGD-914", nhanVienA, benMua, benBan, batDongSan, TinhTrangGiaoDich.THAT_BAI);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldReturnUnauthorizedWhenGuestViewsDetail() throws Exception {
        mockMvc.perform(get(URL, gdCuaA))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerViewsDetail() throws Exception {
        mockMvc.perform(get(URL, gdCuaA).with(khachHang()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnTransactionAndPropertyWhenStaffViewsOwnTransaction() throws Exception {
        mockMvc.perform(get(URL, gdCuaA).with(nhanVienA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maGd", is("TGD-911")))
                .andExpect(jsonPath("$.data.moTa", is("Mô tả TGD-911")))
                .andExpect(jsonPath("$.data.nhanVien.maNv", is("TNV-911")))
                .andExpect(jsonPath("$.data.nhanVien.hoTen", is("Nhân Viên A")))
                .andExpect(jsonPath("$.data.benMua.maKh", is("TKH-911")))
                .andExpect(jsonPath("$.data.benBan.hoTen", is("Người Bán Chi Tiết")))
                .andExpect(jsonPath("$.data.tinhTrang", is("DANG_XU_LY")))
                .andExpect(jsonPath("$.data.batDongSan.maBds", is("TBDS-911")))
                .andExpect(jsonPath("$.data.batDongSan.loaiBds", is("NHA_O")))
                .andExpect(jsonPath("$.data.batDongSan.viTri", is("TRUNG_TAM")))
                .andExpect(jsonPath("$.data.batDongSan.ghiChu", is("Ghi chú kiểm thử")))
                .andExpect(jsonPath("$.data.batDongSan.tinhTrang", is("CO_SAN")))
                .andExpect(jsonPath("$.data.coTheSua", is(true)))
                .andExpect(jsonPath("$.data.coTheXoa", is(true)));
    }

    @Test
    void shouldFlagOnlyOwnTransactionInProgressAsDeletableInListForStaff() throws Exception {
        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-91").with(nhanVienA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(4)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-911')].coTheXoa", contains(true)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-912')].coTheXoa", contains(false)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-913')].coTheXoa", contains(false)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-914')].coTheXoa", contains(false)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldFlagEveryTransactionExceptSuccessfulAsDeletableInListForAdmin() throws Exception {
        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-91"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-912')].coTheXoa", contains(true)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-913')].coTheXoa", contains(false)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-914')].coTheXoa", contains(true)));
    }

    @Test
    void shouldNotAllowEditOrDeleteWhenStaffViewsAnotherStaffTransaction() throws Exception {
        mockMvc.perform(get(URL, gdCuaB).with(nhanVienA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maGd", is("TGD-912")))
                .andExpect(jsonPath("$.data.coTheSua", is(false)))
                .andExpect(jsonPath("$.data.coTheXoa", is(false)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldAllowEditButNotDeleteWhenAdminViewsSuccessfulTransaction() throws Exception {
        mockMvc.perform(get(URL, gdThanhCong))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coTheSua", is(true)))
                .andExpect(jsonPath("$.data.coTheXoa", is(false)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnNotFoundWhenTransactionDoesNotExist() throws Exception {
        mockMvc.perform(get(URL, ID_KHONG_TON_TAI))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_TIM_THAY)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldShowDetailWhenStaffMemberIsSoftDeleted() throws Exception {
        entityManager.remove(entityManager.find(NhanVien.class, nhanVienA.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL, gdCuaA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maGd", is("TGD-911")))
                .andExpect(jsonPath("$.data.nhanVien", nullValue()))
                .andExpect(jsonPath("$.data.benMua.maKh", is("TKH-911")));
    }

    @Test
    void shouldSoftDeleteWhenStaffDeletesOwnTransactionInProgress() throws Exception {
        mockMvc.perform(delete(URL, gdCuaA).with(nhanVienA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is(GiaoDichController.MSG_XOA_THANH_CONG)));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL, gdCuaA).with(nhanVienA()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-911").with(nhanVienA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(0)));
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
                .andExpect(status().isNotFound());
    }

    private RequestPostProcessor nhanVienA() {
        JwtPrincipal principal = new JwtPrincipal(taiKhoanA.getId(), "tnv911", List.of(ROLE_NHAN_VIEN));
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
        bds.setMaBds("TBDS-911");
        bds.setKhachHang(chuSoHuu);
        bds.setLoaiBds(LoaiBds.NHA_O);
        bds.setDiaChi("Địa chỉ BĐS chi tiết");
        bds.setViTri(ViTri.TRUNG_TAM);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(new BigDecimal("80"));
        bds.setGia(new BigDecimal("2000000000"));
        bds.setNgayDang(LocalDate.of(2099, 1, 1));
        bds.setGhiChu("Ghi chú kiểm thử");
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
        gd.setNgayGd(LocalDate.of(2099, 2, 1));
        gd.setTyLeHoaHong(new BigDecimal("1.50"));
        gd.setTinhTrang(tinhTrang);
        entityManager.persist(gd);
        return gd.getId();
    }
}
