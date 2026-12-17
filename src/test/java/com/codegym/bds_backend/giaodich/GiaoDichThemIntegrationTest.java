package com.codegym.bds_backend.giaodich;

import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_ADMIN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.ROLE_NHAN_VIEN;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.dangNhap;
import static com.codegym.bds_backend.giaodich.GiaoDichTestData.khachHangDangNhap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.giaodich.dto.GiaoDichRequest;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** SRS 5.8.3 POST /api/v1/giao-dich. Each test creates its own data and rolls it back. */
@SpringBootTest
@Transactional
@RecordApplicationEvents
class GiaoDichThemIntegrationTest {

    private static final String URL = "/api/v1/giao-dich";
    private static final String NGAY = "2026-11-20";

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    private NhanVien nhanVienA;
    private TaiKhoan taiKhoanA;
    private NhanVien nhanVienB;
    private TaiKhoan taiKhoanAdmin;
    private KhachHang benMua;
    private KhachHang benBan;
    private KhachHang khachKhac;
    private BatDongSan batDongSan;
    private Long gdDangXuLyCu;
    private Long gdThatBaiCu;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        GiaoDichTestData data = new GiaoDichTestData(entityManager);

        nhanVienA = data.nhanVien("TNV-941", "Nhân Viên Tạo", "0900000941", false);
        taiKhoanA = data.taiKhoan(nhanVienA);
        nhanVienB = data.nhanVien("TNV-942", "Nhân Viên Được Chọn", "0900000942", false);
        taiKhoanAdmin = data.taiKhoan(data.nhanVien("TNV-949", "Quản Trị Tạo", "0900000949", true));

        benMua = data.khachHang("TKH-941", "Người Mua Mới", "0900000943");
        benBan = data.khachHang("TKH-942", "Chủ Nhà", "0900000944");
        khachKhac = data.khachHang("TKH-943", "Khách Khác", "0900000945");
        batDongSan = data.batDongSan("TBDS-941", benBan);
        KhachHang nguoiMuaCu = data.khachHang("TKH-944", "Người Mua Cũ", "0900000946");
        gdDangXuLyCu = data.giaoDich("TGD-941", LocalDate.of(2026, 11, 1), nhanVienB, nguoiMuaCu, benBan,
                batDongSan, TinhTrangGiaoDich.DANG_XU_LY).getId();
        gdThatBaiCu = data.giaoDich("TGD-942", LocalDate.of(2026, 10, 1), nhanVienB, nguoiMuaCu, benBan,
                batDongSan, TinhTrangGiaoDich.THAT_BAI).getId();
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldReturnUnauthorizedWhenGuestCreates() throws Exception {
        mockMvc.perform(taoGiaoDich(hopLe(null)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenCustomerCreates() throws Exception {
        mockMvc.perform(taoGiaoDich(hopLe(null)).with(khachHangDangNhap()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldCreateInProgressTransactionForSignedInStaffByDefault() throws Exception {
        mockMvc.perform(taoGiaoDich(hopLe(null)).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is(GiaoDichController.MSG_THEM_THANH_CONG)))
                .andExpect(jsonPath("$.data.maGd", startsWith("GD")))
                .andExpect(jsonPath("$.data.moTa", is("Khách xem nhà lần 2")))
                .andExpect(jsonPath("$.data.nhanVien.maNv", is("TNV-941")))
                .andExpect(jsonPath("$.data.benMua.maKh", is("TKH-941")))
                .andExpect(jsonPath("$.data.benBan.maKh", is("TKH-942")))
                .andExpect(jsonPath("$.data.batDongSan.maBds", is("TBDS-941")))
                .andExpect(jsonPath("$.data.soTien").value(1800000000))
                .andExpect(jsonPath("$.data.ngayGd", is(NGAY)))
                .andExpect(jsonPath("$.data.tyLeHoaHong").value(1.5))
                .andExpect(jsonPath("$.data.tinhTrang", is("DANG_XU_LY")))
                .andExpect(jsonPath("$.data.coTheSua", is(true)))
                .andExpect(jsonPath("$.data.coTheXoa", is(true)));
    }

    @Test
    void shouldPublishNhatKyTaoGiaoDichWithSignedInStaff(ApplicationEvents events) throws Exception {
        mockMvc.perform(taoGiaoDich(hopLe(null)).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isCreated());

        List<NhatKyEvent> nhatKy = events.stream(NhatKyEvent.class)
                .filter(e -> e.hanhDong() == HanhDongNhatKy.TAO_GIAO_DICH)
                .toList();
        assertThat(nhatKy).hasSize(1);
        assertThat(nhatKy.get(0).taiKhoanId()).isEqualTo(taiKhoanA.getId());
        assertThat(nhatKy.get(0).vaiTro()).isEqualTo("NHAN_VIEN");
        assertThat(nhatKy.get(0).doiTuong()).isEqualTo("GIAO_DICH");
        assertThat(nhatKy.get(0).moTa()).contains("maBds=TBDS-941");
    }

    @Test
    void shouldLetAdminPickTheStaffMember() throws Exception {
        mockMvc.perform(taoGiaoDich(hopLe(nhanVienB.getId())).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.nhanVien.maNv", is("TNV-942")));
    }

    @Test
    void shouldForbidStaffFromPickingAnotherStaffMember() throws Exception {
        mockMvc.perform(taoGiaoDich(hopLe(nhanVienB.getId())).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_CHI_TAO_CHO_MINH)));
    }

    @Test
    void shouldAskForAllRequiredFields() throws Exception {
        mockMvc.perform(taoGiaoDich("{}").with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichRequest.MSG_CHUA_NHAP_DU)));
    }

    @Test
    void shouldRejectMoneyThatIsNotDigits() throws Exception {
        String body = json(null, benMua.getId(), benBan.getId(), "TBDS-941", "18 tỷ", NGAY, "DANG_XU_LY");
        mockMvc.perform(taoGiaoDich(body).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichRequest.MSG_SO_TIEN)));
    }

    @Test
    void shouldRejectInvalidBuyer() throws Exception {
        assertBenMuaKhongHopLe(Long.MAX_VALUE);
        assertBenMuaKhongHopLe(benBan.getId());

        KhachHang khongPhaiKhachMua = entityManager.find(KhachHang.class, khachKhac.getId());
        khongPhaiKhachMua.setLaKhMua(false);
        entityManager.flush();
        assertBenMuaKhongHopLe(khachKhac.getId());
    }

    @Test
    void shouldAcceptBuyerWhoseSellingRequestIsStillPending() throws Exception {
        // CHO_DUYET is about the right to post properties for sale, not about buying.
        entityManager.find(KhachHang.class, benMua.getId()).setTrangThaiDuyet(TrangThaiDuyet.CHO_DUYET);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(taoGiaoDich(hopLe(null)).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.benMua.maKh", is("TKH-941")));
    }

    @Test
    void shouldAcceptTodayAndRejectTomorrowInVietnamTime() throws Exception {
        LocalDate homNay = LocalDate.now(GiaoDichService.MUI_GIO_VN);
        String today = json(null, benMua.getId(), benBan.getId(), "TBDS-941", "1800000000",
                homNay.toString(), null);
        mockMvc.perform(taoGiaoDich(today).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.ngayGd", is(homNay.toString())));

        String tomorrow = json(null, benMua.getId(), benBan.getId(), "TBDS-941", "1800000000",
                homNay.plusDays(1).toString(), null);
        mockMvc.perform(taoGiaoDich(tomorrow).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichRequest.MSG_NGAY_GD)))
                .andExpect(jsonPath("$.errors[0].field", is("ngayGd")));
    }

    @Test
    void shouldRejectSellerWhoDoesNotOwnTheProperty() throws Exception {
        String body = json(null, benMua.getId(), khachKhac.getId(), "TBDS-941", "1800000000", NGAY, null);
        mockMvc.perform(taoGiaoDich(body).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_BEN_BAN_KHONG_HOP_LE)))
                .andExpect(jsonPath("$.errors[0].field", is("khBanId")));
    }

    @Test
    void shouldRejectUnknownOrSoldProperty() throws Exception {
        String unknown = json(null, benMua.getId(), benBan.getId(), "KHONG-CO", "1800000000", NGAY, null);
        mockMvc.perform(taoGiaoDich(unknown).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_BDS_KHONG_HOP_LE)));

        entityManager.find(BatDongSan.class, batDongSan.getId()).setTinhTrang(TinhTrangBds.DA_BAN);
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(taoGiaoDich(hopLe(null)).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_BDS_DA_BAN)));
    }

    @Test
    void shouldSellPropertyAndFailOtherInProgressTransactionsWhenCreatedAsSuccessful() throws Exception {
        String body = json(null, benMua.getId(), benBan.getId(), "tbds-941", "1800000000", NGAY, "THANH_CONG");
        mockMvc.perform(taoGiaoDich(body).with(dangNhap(taiKhoanAdmin, ROLE_ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.tinhTrang", is("THANH_CONG")))
                .andExpect(jsonPath("$.data.batDongSan.tinhTrang", is("DA_BAN")));
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(BatDongSan.class, batDongSan.getId()).getTinhTrang())
                .isEqualTo(TinhTrangBds.DA_BAN);
        assertThat(entityManager.find(GiaoDich.class, gdDangXuLyCu).getTinhTrang())
                .isEqualTo(TinhTrangGiaoDich.THAT_BAI);
        assertThat(entityManager.find(GiaoDich.class, gdThatBaiCu).getTinhTrang())
                .isEqualTo(TinhTrangGiaoDich.THAT_BAI);
    }

    @Test
    void shouldRejectLockedAccountEvenWithValidToken() throws Exception {
        entityManager.find(TaiKhoan.class, taiKhoanA.getId()).setBiKhoa(true);
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(taoGiaoDich(hopLe(null)).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_TAI_KHOAN_KHONG_HOP_LE)));
    }

    private void assertBenMuaKhongHopLe(Long khMuaId) throws Exception {
        String body = json(null, khMuaId, benBan.getId(), "TBDS-941", "1800000000", NGAY, null);
        mockMvc.perform(taoGiaoDich(body).with(dangNhap(taiKhoanA, ROLE_NHAN_VIEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(GiaoDichService.MSG_BEN_MUA_KHONG_HOP_LE)))
                .andExpect(jsonPath("$.errors[0].field", is("khMuaId")));
    }

    private String hopLe(Long nhanVienId) {
        return json(nhanVienId, benMua.getId(), benBan.getId(), "TBDS-941", "1800000000", NGAY, null);
    }

    private static String json(Long nhanVienId, Long khMuaId, Long khBanId, String maBds, String soTien,
            String ngayGd, String tinhTrang) {
        return """
                {"nhanVienId": %s, "moTa": "Khách xem nhà lần 2", "khMuaId": %s, "khBanId": %s,
                 "maBds": "%s", "soTien": "%s", "ngayGd": "%s", "tyLeHoaHong": 1.5, "tinhTrang": %s}
                """.formatted(nhanVienId, khMuaId, khBanId, maBds, soTien, ngayGd,
                tinhTrang == null ? "null" : "\"" + tinhTrang + "\"");
    }

    private static MockHttpServletRequestBuilder taoGiaoDich(String body) {
        return post(URL).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
