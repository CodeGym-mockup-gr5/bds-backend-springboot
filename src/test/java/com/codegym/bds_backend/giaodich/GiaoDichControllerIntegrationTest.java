package com.codegym.bds_backend.giaodich;

import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_ADMIN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_NHAN_VIEN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.dangNhap;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.khachHangDangNhap;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * SRS 5.8.1 list. Each test creates its own staff, admin, customers, property and transactions, dated far in
 * the future so they sort first, and rolls everything back.
 */
@SpringBootTest
@Transactional
class GiaoDichControllerIntegrationTest {

    private static final String URL = "/api/v1/giao-dich";

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private NhanVien nhanVien;
    private TaiKhoan taiKhoanNhanVien;
    private TaiKhoan taiKhoanAdmin;
    private KhachHang benMua;
    private BatDongSan batDongSan;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        GiaoDichTestData data = new GiaoDichTestData(entityManager);

        nhanVien = data.nhanVien("TNV-901", "Nhân Viên Kiểm Thử", "0900000900", false);
        taiKhoanNhanVien = data.taiKhoan(nhanVien);
        taiKhoanAdmin = data.taiKhoan(data.nhanVien("TNV-909", "Quản Trị Kiểm Thử", "0900000909", true));
        benMua = data.khachHang("TKH-901", "Người Mua Kiểm Thử", "0900000901");
        KhachHang benBan = data.khachHang("TKH-902", "Người Bán Kiểm Thử", "0900000902");
        batDongSan = data.batDongSan("TBDS-901", benBan);
        data.giaoDich("TGD-901", LocalDate.of(2099, 1, 2), nhanVien, benMua, benBan, batDongSan,
                TinhTrangGiaoDich.DANG_XU_LY);
        data.giaoDich("TGD-902", LocalDate.of(2099, 1, 1), nhanVien, benMua, benBan, batDongSan,
                TinhTrangGiaoDich.DANG_XU_LY);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldReturnUnauthorizedWhenGuestSearches() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerSearches() throws Exception {
        mockMvc.perform(get(URL).with(khachHangDangNhap()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnNewestFirstWithTenRowsWhenStaffSearchesWithoutKeyword() throws Exception {
        mockMvc.perform(get(URL).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.size", is(10)))
                .andExpect(jsonPath("$.data.content[0].maGd", is("TGD-901")))
                .andExpect(jsonPath("$.data.content[1].maGd", is("TGD-902")));
    }

    @Test
    void shouldReturnRelatedInfoAndDescriptionWhenAdminSearchesByCode() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "tgd-901").with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].maGd", is("TGD-901")))
                .andExpect(jsonPath("$.data.content[0].moTa", is("Mô tả TGD-901")))
                .andExpect(jsonPath("$.data.content[0].nhanVien.maNv", is("TNV-901")))
                .andExpect(jsonPath("$.data.content[0].benMua.maKh", is("TKH-901")))
                .andExpect(jsonPath("$.data.content[0].benBan.maKh", is("TKH-902")))
                .andExpect(jsonPath("$.data.content[0].batDongSan.maBds", is("TBDS-901")))
                .andExpect(jsonPath("$.data.content[0].tinhTrang", is("DANG_XU_LY")));
    }

    @Test
    void shouldMatchStaffCustomerNamesAndPropertyCode() throws Exception {
        for (String tuKhoa : List.of("Nhân Viên Kiểm Thử", "Người Mua Kiểm Thử", "Người Bán Kiểm Thử", "tbds-901")) {
            mockMvc.perform(get(URL).param("tuKhoa", tuKhoa).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.content[*].maGd", containsInAnyOrder("TGD-901", "TGD-902")));
        }
    }

    @Test
    void shouldTreatUnderscoreLiterallyWhenSearching() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "TGD_901").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(0)))
                .andExpect(jsonPath("$.data.content", hasSize(0)));
    }

    @Test
    void shouldKeepStaffCodeAndNameAndStillFindByNameWhenStaffMemberIsSoftDeleted() throws Exception {
        entityManager.remove(entityManager.find(NhanVien.class, nhanVien.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL).param("tuKhoa", "Nhân Viên Kiểm Thử").with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].maGd", containsInAnyOrder("TGD-901", "TGD-902")))
                .andExpect(jsonPath("$.data.content[0].nhanVien.maNv", is("TNV-901")))
                .andExpect(jsonPath("$.data.content[0].nhanVien.hoTen", is("Nhân Viên Kiểm Thử")));
    }

    @Test
    void shouldKeepBuyerAndPropertyWhenTheyAreSoftDeleted() throws Exception {
        entityManager.remove(entityManager.find(KhachHang.class, benMua.getId()));
        entityManager.remove(entityManager.find(BatDongSan.class, batDongSan.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL).param("tuKhoa", "TGD-901").with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].benMua.maKh", is("TKH-901")))
                .andExpect(jsonPath("$.data.content[0].benMua.hoTen", is("Người Mua Kiểm Thử")))
                .andExpect(jsonPath("$.data.content[0].batDongSan.maBds", is("TBDS-901")));
    }

    @Test
    void shouldFilterByStatus() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "TGD-90").param("tinhTrang", "DANG_XU_LY")
                        .with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(2)));
        mockMvc.perform(get(URL).param("tuKhoa", "TGD-90").param("tinhTrang", "THANH_CONG")
                        .with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(0)));
    }

    @Test
    void shouldFilterByInclusiveDateRange() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "TGD-90").param("tuNgay", "2099-01-02").param("denNgay", "2099-01-02")
                        .with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].maGd", is("TGD-901")));
        mockMvc.perform(get(URL).param("tuKhoa", "TGD-90").param("denNgay", "2099-01-01")
                        .with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].maGd", is("TGD-902")));
    }

    @Test
    void shouldReturnBadRequestWhenEndDateIsBeforeStartDate() throws Exception {
        mockMvc.perform(get(URL).param("tuNgay", "2099-01-02").param("denNgay", "2099-01-01")
                        .with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHOANG_NGAY)))
                .andExpect(jsonPath("$.errors[0].field", is("denNgay")));
    }

    @Test
    void shouldReturnBadRequestWhenStatusOrDateIsInvalid() throws Exception {
        mockMvc.perform(get(URL).param("tinhTrang", "KHONG_CO").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(URL).param("tuNgay", "01/09/2026").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnBadRequestWhenPageSizeIsTooLarge() throws Exception {
        mockMvc.perform(get(URL).param("size", "101").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }
}
