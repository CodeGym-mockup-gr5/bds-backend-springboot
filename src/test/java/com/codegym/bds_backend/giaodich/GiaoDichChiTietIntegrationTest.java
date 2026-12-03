package com.codegym.bds_backend.giaodich;

import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_ADMIN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_NHAN_VIEN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.dangNhap;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.khachHangDangNhap;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** SRS 5.8.2 GET /api/v1/giao-dich/{id}. Each test creates its own data and rolls it back. */
@SpringBootTest
@Transactional
class GiaoDichChiTietIntegrationTest {

    private static final String URL = "/api/v1/giao-dich/{id}";
    private static final long ID_KHONG_TON_TAI = Long.MAX_VALUE;
    private static final LocalDate NGAY_GD = LocalDate.of(2099, 4, 1);

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private NhanVien nhanVienA;
    private TaiKhoan taiKhoanA;
    private NhanVien admin;
    private TaiKhoan taiKhoanAdmin;
    private KhachHang benMua;
    private BatDongSan batDongSan;
    private Long gdCuaA;
    private Long gdCuaB;
    private Long gdThanhCong;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        GiaoDichTestData data = new GiaoDichTestData(entityManager);

        nhanVienA = data.nhanVien("TNV-931", "Nhân Viên Chi Tiết", "0900000931", false);
        taiKhoanA = data.taiKhoan(nhanVienA);
        NhanVien nhanVienB = data.nhanVien("TNV-932", "Nhân Viên Khác", "0900000932", false);
        admin = data.nhanVien("TNV-939", "Quản Trị Chi Tiết", "0900000939", true);
        taiKhoanAdmin = data.taiKhoan(admin);

        benMua = data.khachHang("TKH-931", "Người Mua Chi Tiết", "0900000933");
        KhachHang benBan = data.khachHang("TKH-932", "Người Bán Chi Tiết", "0900000934");
        batDongSan = data.batDongSan("TBDS-931", benBan);
        batDongSan.setGhiChu("Ghi chú chi tiết");

        gdCuaA = data.giaoDich("TGD-931", NGAY_GD, nhanVienA, benMua, benBan, batDongSan,
                TinhTrangGiaoDich.DANG_XU_LY).getId();
        gdCuaB = data.giaoDich("TGD-932", NGAY_GD, nhanVienB, benMua, benBan, batDongSan,
                TinhTrangGiaoDich.DANG_XU_LY).getId();
        gdThanhCong = data.giaoDich("TGD-933", NGAY_GD, nhanVienA, benMua, benBan, batDongSan,
                TinhTrangGiaoDich.THANH_CONG).getId();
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
        mockMvc.perform(get(URL, gdCuaA).with(khachHangDangNhap()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnTransactionAndPropertyWhenStaffViewsOwnTransaction() throws Exception {
        mockMvc.perform(get(URL, gdCuaA).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maGd", is("TGD-931")))
                .andExpect(jsonPath("$.data.moTa", is("Mô tả TGD-931")))
                .andExpect(jsonPath("$.data.nhanVien.maNv", is("TNV-931")))
                .andExpect(jsonPath("$.data.nhanVien.hoTen", is("Nhân Viên Chi Tiết")))
                .andExpect(jsonPath("$.data.benMua.maKh", is("TKH-931")))
                .andExpect(jsonPath("$.data.benBan.hoTen", is("Người Bán Chi Tiết")))
                .andExpect(jsonPath("$.data.soTien").value(2000000000))
                .andExpect(jsonPath("$.data.ngayGd", is("2099-04-01")))
                .andExpect(jsonPath("$.data.tinhTrang", is("DANG_XU_LY")))
                .andExpect(jsonPath("$.data.batDongSan.maBds", is("TBDS-931")))
                .andExpect(jsonPath("$.data.batDongSan.loaiBds", is("NHA_O")))
                .andExpect(jsonPath("$.data.batDongSan.viTri", is("TRUNG_TAM")))
                .andExpect(jsonPath("$.data.batDongSan.huong", is("DONG")))
                .andExpect(jsonPath("$.data.batDongSan.ghiChu", is("Ghi chú chi tiết")))
                .andExpect(jsonPath("$.data.batDongSan.tinhTrang", is("CO_SAN")))
                .andExpect(jsonPath("$.data.coTheSua", is(true)))
                .andExpect(jsonPath("$.data.coTheXoa", is(true)));
    }

    @Test
    void shouldNotAllowEditOrDeleteWhenStaffViewsAnotherStaffTransaction() throws Exception {
        mockMvc.perform(get(URL, gdCuaB).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maGd", is("TGD-932")))
                .andExpect(jsonPath("$.data.coTheSua", is(false)))
                .andExpect(jsonPath("$.data.coTheXoa", is(false)));
    }

    @Test
    void shouldAllowEditButNotDeleteWhenAdminViewsSuccessfulTransaction() throws Exception {
        mockMvc.perform(get(URL, gdThanhCong).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coTheSua", is(true)))
                .andExpect(jsonPath("$.data.coTheXoa", is(false)));
    }

    @Test
    void shouldReturnNotFoundWhenTransactionDoesNotExist() throws Exception {
        mockMvc.perform(get(URL, ID_KHONG_TON_TAI).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_TIM_THAY)));
    }

    @Test
    void shouldReturnNotFoundWhenTransactionWasDeleted() throws Exception {
        mockMvc.perform(delete(URL, gdCuaA).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL, gdCuaA).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldKeepStaffBuyerAndPropertyInfoWhenTheyAreSoftDeleted() throws Exception {
        entityManager.remove(entityManager.find(NhanVien.class, nhanVienA.getId()));
        entityManager.remove(entityManager.find(KhachHang.class, benMua.getId()));
        entityManager.remove(entityManager.find(BatDongSan.class, batDongSan.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL, gdCuaA).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nhanVien.maNv", is("TNV-931")))
                .andExpect(jsonPath("$.data.nhanVien.hoTen", is("Nhân Viên Chi Tiết")))
                .andExpect(jsonPath("$.data.benMua.maKh", is("TKH-931")))
                .andExpect(jsonPath("$.data.batDongSan.maBds", is("TBDS-931")))
                .andExpect(jsonPath("$.data.batDongSan.diaChi", is("Địa chỉ BĐS kiểm thử")));
    }

    @Test
    void shouldRejectLockedAccountEvenWithValidToken() throws Exception {
        entityManager.find(TaiKhoan.class, taiKhoanA.getId()).setBiKhoa(true);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL, gdCuaA).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_TAI_KHOAN_KHONG_HOP_LE)));
    }

    @Test
    void shouldRejectDeletedAdminAccountEvenWithAdminToken() throws Exception {
        entityManager.remove(entityManager.find(NhanVien.class, admin.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL, gdCuaA).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_TAI_KHOAN_KHONG_HOP_LE)));
    }

    @Test
    void shouldTreatDemotedAdminAsStaffEvenWithAdminToken() throws Exception {
        entityManager.find(NhanVien.class, admin.getId()).setLaAdmin(false);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL, gdThanhCong).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coTheSua", is(false)))
                .andExpect(jsonPath("$.data.coTheXoa", is(false)));
    }
}
