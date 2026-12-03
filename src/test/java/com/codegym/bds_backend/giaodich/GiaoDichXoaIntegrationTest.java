package com.codegym.bds_backend.giaodich;

import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_ADMIN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_NHAN_VIEN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.dangNhap;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.khachHangDangNhap;
import static org.hamcrest.Matchers.contains;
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

/**
 * Delete button on the transaction list: the coTheXoa flag on each row, DELETE /api/v1/giao-dich/{id},
 * and the account checks done against the database rather than the token.
 */
@SpringBootTest
@Transactional
class GiaoDichXoaIntegrationTest {

    private static final String URL = "/api/v1/giao-dich/{id}";
    private static final String LIST_URL = "/api/v1/giao-dich";
    private static final long ID_KHONG_TON_TAI = Long.MAX_VALUE;
    private static final LocalDate NGAY_GD = LocalDate.of(2099, 3, 1);

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private NhanVien nhanVienA;
    private TaiKhoan taiKhoanA;
    private NhanVien admin;
    private TaiKhoan taiKhoanAdmin;
    private Long gdCuaA;
    private Long gdCuaB;
    private Long gdThanhCong;
    private Long gdThatBai;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        GiaoDichTestData data = new GiaoDichTestData(entityManager);

        nhanVienA = data.nhanVien("TNV-921", "Nhân Viên A", "0900000921", false);
        taiKhoanA = data.taiKhoan(nhanVienA);
        NhanVien nhanVienB = data.nhanVien("TNV-922", "Nhân Viên B", "0900000922", false);
        admin = data.nhanVien("TNV-929", "Quản Trị", "0900000929", true);
        taiKhoanAdmin = data.taiKhoan(admin);

        KhachHang benMua = data.khachHang("TKH-921", "Người Mua Xóa", "0900000923");
        KhachHang benBan = data.khachHang("TKH-922", "Người Bán Xóa", "0900000924");
        BatDongSan bds = data.batDongSan("TBDS-921", benBan);

        gdCuaA = data.giaoDich("TGD-921", NGAY_GD, nhanVienA, benMua, benBan, bds,
                TinhTrangGiaoDich.DANG_XU_LY).getId();
        gdCuaB = data.giaoDich("TGD-922", NGAY_GD, nhanVienB, benMua, benBan, bds,
                TinhTrangGiaoDich.DANG_XU_LY).getId();
        gdThanhCong = data.giaoDich("TGD-923", NGAY_GD, nhanVienA, benMua, benBan, bds,
                TinhTrangGiaoDich.THANH_CONG).getId();
        gdThatBai = data.giaoDich("TGD-924", NGAY_GD, nhanVienA, benMua, benBan, bds,
                TinhTrangGiaoDich.THAT_BAI).getId();
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldFlagOnlyOwnTransactionInProgressAsDeletableInListForStaff() throws Exception {
        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-92").with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(4)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-921')].coTheXoa", contains(true)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-922')].coTheXoa", contains(false)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-923')].coTheXoa", contains(false)))
                .andExpect(jsonPath("$.data.content[?(@.maGd == 'TGD-924')].coTheXoa", contains(false)));
    }

    @Test
    void shouldFlagEveryTransactionExceptSuccessfulAsDeletableInListForAdmin() throws Exception {
        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-92").with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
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
        mockMvc.perform(delete(URL, gdCuaA).with(khachHangDangNhap()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldSoftDeleteWhenStaffDeletesOwnTransactionInProgress() throws Exception {
        mockMvc.perform(delete(URL, gdCuaA).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is(GiaoDichController.MSG_XOA_THANH_CONG)));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-921").with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(0)));
        mockMvc.perform(delete(URL, gdCuaA).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnForbiddenWhenStaffDeletesAnotherStaffTransaction() throws Exception {
        mockMvc.perform(delete(URL, gdCuaB).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_CO_QUYEN_XOA)));
    }

    @Test
    void shouldReturnForbiddenWhenStaffDeletesOwnFinishedTransaction() throws Exception {
        mockMvc.perform(delete(URL, gdThatBai).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnConflictWhenDeletingSuccessfulTransaction() throws Exception {
        mockMvc.perform(delete(URL, gdThanhCong).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_XOA_THANH_CONG)));
    }

    @Test
    void shouldDeleteFailedTransactionWhenAdmin() throws Exception {
        mockMvc.perform(delete(URL, gdThatBai).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is(GiaoDichController.MSG_XOA_THANH_CONG)));
    }

    @Test
    void shouldReturnNotFoundWhenDeletingMissingTransaction() throws Exception {
        mockMvc.perform(delete(URL, ID_KHONG_TON_TAI).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_TIM_THAY)));
    }

    @Test
    void shouldRejectLockedAccountEvenWithValidToken() throws Exception {
        TaiKhoan taiKhoan = entityManager.find(TaiKhoan.class, taiKhoanA.getId());
        taiKhoan.setBiKhoa(true);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(LIST_URL).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_TAI_KHOAN_KHONG_HOP_LE)));
        mockMvc.perform(delete(URL, gdCuaA).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectDeletedStaffAccountEvenWithValidToken() throws Exception {
        entityManager.remove(entityManager.find(NhanVien.class, nhanVienA.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(LIST_URL).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_TAI_KHOAN_KHONG_HOP_LE)));
        mockMvc.perform(delete(URL, gdCuaA).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectDeletedAdminAccountEvenWithAdminToken() throws Exception {
        entityManager.remove(entityManager.find(NhanVien.class, admin.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(LIST_URL).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(URL, gdThatBai).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldTreatDemotedAdminAsStaffEvenWithAdminToken() throws Exception {
        NhanVien demoted = entityManager.find(NhanVien.class, admin.getId());
        demoted.setLaAdmin(false);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(LIST_URL).param("tuKhoa", "TGD-922").with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].coTheXoa", is(false)));
        mockMvc.perform(delete(URL, gdCuaB).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_CO_QUYEN_XOA)));
    }
}
