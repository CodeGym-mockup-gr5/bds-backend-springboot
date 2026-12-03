package com.codegym.bds_backend.giaodich;

import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_ADMIN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_NHAN_VIEN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.dangNhap;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.khachHangDangNhap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.giaodich.dto.GiaoDichRequest;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** SRS 5.8.4 PUT /api/v1/giao-dich/{id}. Each test creates its own data and rolls it back. */
@SpringBootTest
@Transactional
class GiaoDichSuaIntegrationTest {

    private static final String URL = "/api/v1/giao-dich/{id}";
    private static final LocalDate NGAY_CU = LocalDate.of(2026, 10, 1);

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private TaiKhoan taiKhoanA;
    private NhanVien nhanVienB;
    private TaiKhoan taiKhoanAdmin;
    private KhachHang benMua;
    private KhachHang benBan;
    private BatDongSan bds1;
    private BatDongSan bds2;
    private BatDongSan bds3;
    private Long gdCuaA;
    private Long gdCuaB;
    private Long gdThatBaiCuaA;
    private Long gdThanhCong;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        GiaoDichTestData data = new GiaoDichTestData(entityManager);

        NhanVien nhanVienA = data.nhanVien("TNV-951", "Nhân Viên Sửa", "0900000951", false);
        taiKhoanA = data.taiKhoan(nhanVienA);
        nhanVienB = data.nhanVien("TNV-952", "Nhân Viên Khác", "0900000952", false);
        taiKhoanAdmin = data.taiKhoan(data.nhanVien("TNV-959", "Quản Trị Sửa", "0900000959", true));

        benMua = data.khachHang("TKH-951", "Người Mua Sửa", "0900000953");
        benBan = data.khachHang("TKH-952", "Chủ Nhà Sửa", "0900000954");
        bds1 = data.batDongSan("TBDS-951", benBan);
        bds2 = data.batDongSan("TBDS-952", benBan);
        bds2.setTinhTrang(TinhTrangBds.DA_BAN);
        bds3 = data.batDongSan("TBDS-953", benBan);

        gdCuaA = data.giaoDich("TGD-951", NGAY_CU, nhanVienA, benMua, benBan, bds1,
                TinhTrangGiaoDich.DANG_XU_LY).getId();
        gdCuaB = data.giaoDich("TGD-952", NGAY_CU, nhanVienB, benMua, benBan, bds1,
                TinhTrangGiaoDich.DANG_XU_LY).getId();
        gdThatBaiCuaA = data.giaoDich("TGD-953", NGAY_CU, nhanVienA, benMua, benBan, bds1,
                TinhTrangGiaoDich.THAT_BAI).getId();
        gdThanhCong = data.giaoDich("TGD-954", NGAY_CU, nhanVienB, benMua, benBan, bds2,
                TinhTrangGiaoDich.THANH_CONG).getId();
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldReturnUnauthorizedWhenGuestEdits() throws Exception {
        mockMvc.perform(sua(gdCuaA, json(null, "TBDS-951", "1900000000", null)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerEdits() throws Exception {
        mockMvc.perform(sua(gdCuaA, json(null, "TBDS-951", "1900000000", null)).with(khachHangDangNhap()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldUpdateOwnTransactionInProgressAndKeepItsCode() throws Exception {
        mockMvc.perform(sua(gdCuaA, json(null, "TBDS-951", "1900000000", null))
                        .with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is(GiaoDichController.MSG_SUA_THANH_CONG)))
                .andExpect(jsonPath("$.data.maGd", is("TGD-951")))
                .andExpect(jsonPath("$.data.moTa", is("Đã đặt cọc")))
                .andExpect(jsonPath("$.data.soTien").value(1900000000))
                .andExpect(jsonPath("$.data.ngayGd", is("2026-11-15")))
                .andExpect(jsonPath("$.data.tyLeHoaHong").value(2))
                .andExpect(jsonPath("$.data.nhanVien.maNv", is("TNV-951")))
                .andExpect(jsonPath("$.data.tinhTrang", is("DANG_XU_LY")));
    }

    @Test
    void shouldForbidStaffFromEditingAnotherStaffTransaction() throws Exception {
        mockMvc.perform(sua(gdCuaB, json(null, "TBDS-951", "1900000000", null))
                        .with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_CO_QUYEN_SUA)));
    }

    @Test
    void shouldForbidStaffFromEditingOwnFinishedTransaction() throws Exception {
        mockMvc.perform(sua(gdThatBaiCuaA, json(null, "TBDS-951", "1900000000", null))
                        .with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_CO_QUYEN_SUA)));
    }

    @Test
    void shouldForbidStaffFromHandingTransactionToAnotherStaffMember() throws Exception {
        mockMvc.perform(sua(gdCuaA, json(nhanVienB.getId(), "TBDS-951", "1900000000", null))
                        .with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_CHI_TAO_CHO_MINH)));
    }

    @Test
    void shouldLetAdminHandTransactionToAnotherStaffMember() throws Exception {
        mockMvc.perform(sua(gdCuaA, json(nhanVienB.getId(), "TBDS-951", "1900000000", null))
                        .with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nhanVien.maNv", is("TNV-952")));
    }

    @Test
    void shouldSellPropertyAndFailOtherInProgressWhenBecomingSuccessful() throws Exception {
        mockMvc.perform(sua(gdCuaA, json(null, "TBDS-951", "1900000000", "THANH_CONG"))
                        .with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tinhTrang", is("THANH_CONG")))
                .andExpect(jsonPath("$.data.batDongSan.tinhTrang", is("DA_BAN")));
        lamMoi();

        assertThat(bds(bds1).getTinhTrang()).isEqualTo(TinhTrangBds.DA_BAN);
        assertThat(giaoDich(gdCuaB).getTinhTrang()).isEqualTo(TinhTrangGiaoDich.THAT_BAI);
        assertThat(giaoDich(gdThatBaiCuaA).getTinhTrang()).isEqualTo(TinhTrangGiaoDich.THAT_BAI);
    }

    @Test
    void shouldPutPropertyBackWhenLeavingSuccessful() throws Exception {
        mockMvc.perform(sua(gdThanhCong, json(null, "TBDS-952", "1900000000", "DANG_XU_LY"))
                        .with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tinhTrang", is("DANG_XU_LY")))
                .andExpect(jsonPath("$.data.batDongSan.tinhTrang", is("CO_SAN")));
        lamMoi();

        assertThat(bds(bds2).getTinhTrang()).isEqualTo(TinhTrangBds.CO_SAN);
    }

    @Test
    void shouldLetAdminEditSuccessfulTransactionOnItsOwnSoldProperty() throws Exception {
        mockMvc.perform(sua(gdThanhCong, json(null, "TBDS-952", "1900000000", null))
                        .with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tinhTrang", is("THANH_CONG")))
                .andExpect(jsonPath("$.data.soTien").value(1900000000));
        lamMoi();

        assertThat(bds(bds2).getTinhTrang()).isEqualTo(TinhTrangBds.DA_BAN);
    }

    @Test
    void shouldMoveSaleWhenSuccessfulTransactionChangesProperty() throws Exception {
        mockMvc.perform(sua(gdThanhCong, json(null, "TBDS-953", "1900000000", null))
                        .with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batDongSan.maBds", is("TBDS-953")))
                .andExpect(jsonPath("$.data.batDongSan.tinhTrang", is("DA_BAN")));
        lamMoi();

        assertThat(bds(bds2).getTinhTrang()).isEqualTo(TinhTrangBds.CO_SAN);
        assertThat(bds(bds3).getTinhTrang()).isEqualTo(TinhTrangBds.DA_BAN);
    }

    @Test
    void shouldRejectPropertySoldByAnotherTransaction() throws Exception {
        mockMvc.perform(sua(gdCuaA, json(null, "TBDS-952", "1900000000", null))
                        .with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_BDS_DA_BAN)))
                .andExpect(jsonPath("$.errors[0].field", is("maBds")));
    }

    @Test
    void shouldReturnNotFoundWhenTransactionDoesNotExist() throws Exception {
        mockMvc.perform(sua(Long.MAX_VALUE, json(null, "TBDS-951", "1900000000", null))
                        .with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_KHONG_TIM_THAY)));
    }

    @Test
    void shouldAskForAllRequiredFields() throws Exception {
        mockMvc.perform(sua(gdCuaA, "{}").with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichRequest.MSG_CHUA_NHAP_DU)));
    }

    @Test
    void shouldRejectLockedAccountEvenWithValidToken() throws Exception {
        entityManager.find(TaiKhoan.class, taiKhoanA.getId()).setBiKhoa(true);
        lamMoi();

        mockMvc.perform(sua(gdCuaA, json(null, "TBDS-951", "1900000000", null))
                        .with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_TAI_KHOAN_KHONG_HOP_LE)));
    }

    private void lamMoi() {
        entityManager.flush();
        entityManager.clear();
    }

    private BatDongSan bds(BatDongSan bds) {
        return entityManager.find(BatDongSan.class, bds.getId());
    }

    private GiaoDich giaoDich(Long id) {
        return entityManager.find(GiaoDich.class, id);
    }

    private String json(Long nhanVienId, String maBds, String soTien, String tinhTrang) {
        return """
                {"nhanVienId": %s, "moTa": "Đã đặt cọc", "khMuaId": %s, "khBanId": %s, "maBds": "%s",
                 "soTien": "%s", "ngayGd": "2026-11-15", "tyLeHoaHong": 2, "tinhTrang": %s}
                """.formatted(nhanVienId, benMua.getId(), benBan.getId(), maBds, soTien,
                tinhTrang == null ? "null" : "\"" + tinhTrang + "\"");
    }

    private static MockHttpServletRequestBuilder sua(Long id, String body) {
        return put(URL, id).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
