package com.codegym.bds_backend.giaodich;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Each test creates its own staff member, customers, property and transactions (codes prefixed with "T"),
 * dated far in the future so they sort first. Everything is rolled back after the test.
 */
@SpringBootTest
@Transactional
class GiaoDichControllerIntegrationTest {

    private static final String URL = "/api/v1/giao-dich";
    private static final String ROLE_KHACH_HANG = "ROLE_KHACH_HANG";

    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private GiaoDichRepository giaoDichRepository;

    private NhanVien nhanVien;
    private KhachHang benMua;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        nhanVien = persistNhanVien();
        benMua = persistKhachHang("TKH-901", "Người Mua Kiểm Thử", "0900000901");
        KhachHang benBan = persistKhachHang("TKH-902", "Người Bán Kiểm Thử", "0900000902");
        BatDongSan batDongSan = persistBatDongSan(benBan);
        persistGiaoDich("TGD-901", "Giao dịch kiểm thử mới", LocalDate.of(2099, 1, 2), benBan, batDongSan);
        persistGiaoDich("TGD-902", "Giao dịch kiểm thử cũ", LocalDate.of(2099, 1, 1), benBan, batDongSan);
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
        mockMvc.perform(get(URL).with(khachHang201()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldReturnNewestFirstWithTenRowsWhenStaffSearchesWithoutKeyword() throws Exception {
        int totalCount = (int) giaoDichRepository.count();
        String newestMaGd = giaoDichRepository
                .findAll(PageRequest.of(0, 1, GiaoDichService.DEFAULT_SORT))
                .getContent()
                .get(0)
                .getMaGd();

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.size", is(10)))
                .andExpect(jsonPath("$.data.totalElements", is(totalCount)))
                .andExpect(jsonPath("$.data.content[0].maGd", is(newestMaGd)))
                .andExpect(jsonPath("$.data.content[0].maGd", is("TGD-901")))
                .andExpect(jsonPath("$.data.content[1].maGd", is("TGD-902")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnRelatedInfoAndDescriptionWhenAdminSearchesByCode() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "tgd-901"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].maGd", is("TGD-901")))
                .andExpect(jsonPath("$.data.content[0].moTa", is("Giao dịch kiểm thử mới")))
                .andExpect(jsonPath("$.data.content[0].nhanVien.maNv", is("TNV-901")))
                .andExpect(jsonPath("$.data.content[0].benMua.maKh", is("TKH-901")))
                .andExpect(jsonPath("$.data.content[0].benBan.maKh", is("TKH-902")))
                .andExpect(jsonPath("$.data.content[0].batDongSan.maBds", is("TBDS-901")))
                .andExpect(jsonPath("$.data.content[0].tinhTrang", is("DANG_XU_LY")));
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldMatchStaffCustomerNamesAndPropertyCode() throws Exception {
        for (String tuKhoa : List.of("Nhân Viên Kiểm Thử", "Người Mua Kiểm Thử", "Người Bán Kiểm Thử", "tbds-901")) {
            mockMvc.perform(get(URL).param("tuKhoa", tuKhoa))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.content[*].maGd", containsInAnyOrder("TGD-901", "TGD-902")));
        }
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldTreatUnderscoreLiterallyWhenSearching() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "TGD_901"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(0)))
                .andExpect(jsonPath("$.data.content", hasSize(0)));
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldKeepTransactionWhenStaffMemberIsSoftDeleted() throws Exception {
        entityManager.remove(entityManager.find(NhanVien.class, nhanVien.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL).param("tuKhoa", "TGD-901"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].maGd", is("TGD-901")))
                .andExpect(jsonPath("$.data.content[0].nhanVien", nullValue()))
                .andExpect(jsonPath("$.data.content[0].benMua.maKh", is("TKH-901")));
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldKeepTransactionWhenBuyerIsSoftDeleted() throws Exception {
        entityManager.remove(entityManager.find(KhachHang.class, benMua.getId()));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(URL).param("tuKhoa", "Người Bán Kiểm Thử"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].maGd", containsInAnyOrder("TGD-901", "TGD-902")))
                .andExpect(jsonPath("$.data.content[0].benMua", nullValue()))
                .andExpect(jsonPath("$.data.content[0].benBan.maKh", is("TKH-902")));
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldReturnBadRequestWhenPageSizeIsTooLarge() throws Exception {
        mockMvc.perform(get(URL).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }

    private NhanVien persistNhanVien() {
        NhanVien nv = new NhanVien();
        nv.setMaNv("TNV-901");
        nv.setHoTen("Nhân Viên Kiểm Thử");
        nv.setNgaySinh(LocalDate.of(1995, 1, 1));
        nv.setGioiTinh(GioiTinh.NAM);
        nv.setDiaChi("Địa chỉ kiểm thử");
        nv.setSoDienThoai("0900000900");
        nv.setEmail("tnv901@kiemthu.local");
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
        bds.setMaBds("TBDS-901");
        bds.setKhachHang(chuSoHuu);
        bds.setLoaiBds(LoaiBds.DAT);
        bds.setDiaChi("Địa chỉ BĐS kiểm thử");
        bds.setViTri(ViTri.NGOAI_O);
        bds.setHuong(Huong.NAM);
        bds.setDienTich(new BigDecimal("100"));
        bds.setGia(new BigDecimal("1000000000"));
        bds.setNgayDang(LocalDate.of(2099, 1, 1));
        entityManager.persist(bds);
        return bds;
    }

    private void persistGiaoDich(String maGd, String moTa, LocalDate ngayGd, KhachHang benBan,
            BatDongSan batDongSan) {
        GiaoDich gd = new GiaoDich();
        gd.setMaGd(maGd);
        gd.setMoTa(moTa);
        gd.setNhanVien(nhanVien);
        gd.setKhMua(benMua);
        gd.setKhBan(benBan);
        gd.setBatDongSan(batDongSan);
        gd.setSoTien(new BigDecimal("1000000000"));
        gd.setNgayGd(ngayGd);
        gd.setTyLeHoaHong(new BigDecimal("1.50"));
        entityManager.persist(gd);
    }

    private static RequestPostProcessor khachHang201() {
        JwtPrincipal principal = new JwtPrincipal(201L, "kh201", List.of(ROLE_KHACH_HANG));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(ROLE_KHACH_HANG))));
    }
}
