package com.codegym.bds_backend.giaodich;

import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_ADMIN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_NHAN_VIEN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.dangNhap;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.khachHangDangNhap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.giaodich.dto.GoiYGiaoDichRequest;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * SRS 5.8.5 GET /api/v1/giao-dich/goi-y. Each test creates its own demands and properties and rolls them back.
 * The seed data also produces pairs, so checks look only at the rows of the test demands (codes "TNC-96x").
 */
@SpringBootTest
@Transactional
class GiaoDichGoiYIntegrationTest {

    private static final String URL = "/api/v1/giao-dich/goi-y";
    private static final String NC_DA_DUYET = "TNC-961";
    // Seed data may also contain properties matching the test demand, so only the test properties are checked.
    private static final String CUA_NHU_CAU = "$.data.content[?(@.nhuCau.maNc == '" + NC_DA_DUYET
            + "' && @.batDongSan.maBds =~ /TBDS-.*/)]";

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private TaiKhoan taiKhoanNhanVien;
    private TaiKhoan taiKhoanAdmin;
    private KhachHang khachMua;
    private BatDongSan bdsPhuHop;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        GiaoDichTestData data = new GiaoDichTestData(entityManager);

        NhanVien nhanVien = data.nhanVien("TNV-961", "Nhân Viên Gợi Ý", "0900000961", false);
        taiKhoanNhanVien = data.taiKhoan(nhanVien);
        taiKhoanAdmin = data.taiKhoan(data.nhanVien("TNV-969", "Quản Trị Gợi Ý", "0900000969", true));

        khachMua = data.khachHang("TKH-961", "Khách Mua Gợi Ý", "0900000963");
        KhachHang chuNha = data.khachHang("TKH-962", "Chủ Nhà Gợi Ý", "0900000964");
        KhachHang chuNhaKhac = data.khachHang("TKH-963", "Chủ Nhà Khác", "0900000965");

        bdsPhuHop = data.batDongSan("TBDS-961", chuNha);
        BatDongSan bdsDangGiaoDich = data.batDongSan("TBDS-962", chuNhaKhac);
        data.batDongSan("TBDS-963", khachMua);
        data.batDongSan("TBDS-964", chuNha).setTinhTrang(TinhTrangBds.DA_BAN);
        data.batDongSan("TBDS-965", chuNha).setLoaiBds(LoaiBds.DAT);

        data.nhuCau(NC_DA_DUYET, khachMua, TrangThaiNhuCau.DA_DUYET);
        data.nhuCau("TNC-962", khachMua, TrangThaiNhuCau.CHO_DUYET);
        data.nhuCau("TNC-963", khachMua, TrangThaiNhuCau.TU_CHOI);

        LocalDate ngay = LocalDate.of(2026, 11, 1);
        data.giaoDich("TGD-961", ngay, nhanVien, khachMua, chuNhaKhac, bdsDangGiaoDich,
                TinhTrangGiaoDich.DANG_XU_LY);
        data.giaoDich("TGD-962", ngay, nhanVien, khachMua, chuNha, bdsPhuHop, TinhTrangGiaoDich.THAT_BAI);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldReturnUnauthorizedWhenGuest() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenCustomer() throws Exception {
        mockMvc.perform(get(URL).with(khachHangDangNhap()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldSuggestOnlyTheAvailableMatchingPropertyOfAnotherOwner() throws Exception {
        // TBDS-962 has a transaction in progress with this buyer, TBDS-963 belongs to the buyer,
        // TBDS-964 is sold and TBDS-965 is land: none of them may appear. A failed transaction (TBDS-961)
        // does not block the pair.
        mockMvc.perform(goiY().with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CUA_NHU_CAU + ".batDongSan.maBds", contains("TBDS-961")))
                .andExpect(jsonPath(CUA_NHU_CAU + ".nhuCau.khachMua.maKh", contains("TKH-961")))
                .andExpect(jsonPath(CUA_NHU_CAU + ".batDongSan.chuSoHuu.maKh", contains("TKH-962")))
                .andExpect(jsonPath(CUA_NHU_CAU + ".batDongSan.loaiBds", contains("NHA_O")))
                .andExpect(jsonPath(CUA_NHU_CAU + ".diemPhuHop", contains(100)))
                .andExpect(jsonPath(CUA_NHU_CAU + ".lyDo", hasSize(1)));
    }

    @Test
    void shouldIgnoreDemandsThatAreNotApproved() throws Exception {
        mockMvc.perform(goiY().with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.nhuCau.maNc == 'TNC-962')]", empty()))
                .andExpect(jsonPath("$.data.content[?(@.nhuCau.maNc == 'TNC-963')]", empty()));
    }

    @Test
    void shouldDropPairOnceBuyerHasTransactionInProgressForIt() throws Exception {
        GiaoDichTestData data = new GiaoDichTestData(entityManager);
        data.giaoDich("TGD-963", LocalDate.of(2026, 11, 2), entityManager.find(NhanVien.class,
                        taiKhoanNhanVien.getNhanVien().getId()), entityManager.find(KhachHang.class, khachMua.getId()),
                entityManager.find(BatDongSan.class, bdsPhuHop.getId()).getKhachHang(),
                entityManager.find(BatDongSan.class, bdsPhuHop.getId()), TinhTrangGiaoDich.DANG_XU_LY);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(goiY().with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CUA_NHU_CAU, empty()));
    }

    @Test
    void shouldDropDemandsOfSoftDeletedCustomer() throws Exception {
        entityManager.remove(entityManager.find(KhachHang.class, khachMua.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(goiY().with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CUA_NHU_CAU, empty()));
    }

    @Test
    void shouldApplyTypeLocationAndScoreFilters() throws Exception {
        mockMvc.perform(goiY().param("loaiBds", "DAT").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CUA_NHU_CAU, empty()))
                .andExpect(jsonPath("$.data.content[*].batDongSan.loaiBds", everyItem(is("DAT"))));
        mockMvc.perform(goiY().param("viTri", "NGOAI_O").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CUA_NHU_CAU, empty()))
                .andExpect(jsonPath("$.data.content[*].batDongSan.viTri", everyItem(is("NGOAI_O"))));
        mockMvc.perform(goiY().param("diemToiThieu", "90").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CUA_NHU_CAU + ".batDongSan.maBds", contains("TBDS-961")))
                .andExpect(jsonPath("$.data.content[*].diemPhuHop", everyItem(greaterThanOrEqualTo(90))));
    }

    @Test
    void shouldRejectScoreOutsideSixtyToHundred() throws Exception {
        for (String diem : List.of("59", "101")) {
            mockMvc.perform(get(URL).param("diemToiThieu", diem).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message", is(GoiYGiaoDichRequest.MSG_DIEM)));
        }
    }

    @Test
    void shouldSortByScoreDescendingAndPageTenRowsByDefault() throws Exception {
        String body = mockMvc.perform(get(URL).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size", is(10)))
                .andReturn().getResponse().getContentAsString();
        List<Integer> diem = JsonPath.read(body, "$.data.content[*].diemPhuHop");
        assertThat(diem).isSortedAccordingTo((a, b) -> Integer.compare(b, a));

        mockMvc.perform(get(URL).param("size", "1").with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.size", is(1)));
    }

    @Test
    void shouldRejectLockedAccountEvenWithValidToken() throws Exception {
        entityManager.find(TaiKhoan.class, taiKhoanNhanVien.getId()).setBiKhoa(true);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL).with(dangNhap(taiKhoanNhanVien, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_TAI_KHOAN_KHONG_HOP_LE)));
    }

    /** Large page and the highest score band, so the test demand is always on the first page. */
    private static MockHttpServletRequestBuilder goiY() {
        return get(URL).param("size", "100");
    }
}
