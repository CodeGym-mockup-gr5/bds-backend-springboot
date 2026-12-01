package com.codegym.bds_backend.giaodich;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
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
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class GiaoDichControllerIntegrationTest {

    private static final String URL = "/api/v1/giao-dich";
    private static final String ROLE_KHACH_HANG = "ROLE_KHACH_HANG";

    private MockMvc mockMvc;

    @Autowired
    private GiaoDichRepository giaoDichRepository;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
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
    void shouldReturnNewestFirstWithTwentyRowsWhenStaffSearchesWithoutKeyword() throws Exception {
        int totalCount = (int) giaoDichRepository.count();
        String newestMaGd = giaoDichRepository
                .findAll(PageRequest.of(0, 1, GiaoDichService.SAP_XEP_MAC_DINH))
                .getContent()
                .get(0)
                .getMaGd();

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.size", is(20)))
                .andExpect(jsonPath("$.data.totalElements", is(totalCount)))
                .andExpect(jsonPath("$.data.content", hasSize(lessThanOrEqualTo(20))))
                .andExpect(jsonPath("$.data.content[0].maGd", is(newestMaGd)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldReturnTransactionWithRelatedInfoWhenAdminSearchesByCode() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "gd505"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].maGd", hasItems("GD505")))
                .andExpect(jsonPath("$.data.content[0].nhanVien.maNv", is("MNV-102")))
                .andExpect(jsonPath("$.data.content[0].benMua.maKh", is("KH206")))
                .andExpect(jsonPath("$.data.content[0].benBan.maKh", is("KH203")))
                .andExpect(jsonPath("$.data.content[0].batDongSan.maBds", is("BDS303")))
                .andExpect(jsonPath("$.data.content[0].tinhTrang", is("DANG_XU_LY")));
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldMatchBuyerOrSellerNameWhenKeywordIsCustomerName() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "Vũ Văn Phúc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].maGd", hasItems("GD501", "GD505")));
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldMatchPropertyCodeWhenKeywordIsPropertyCode() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "BDS308"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].maGd", hasItems("GD508")));
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldReturnEmptyPageWhenKeywordIsOnlyWildcard() throws Exception {
        mockMvc.perform(get(URL).param("tuKhoa", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(0)))
                .andExpect(jsonPath("$.data.content", hasSize(0)));
    }

    @Test
    @WithMockUser(roles = "NHAN_VIEN")
    void shouldReturnBadRequestWhenPageSizeIsTooLarge() throws Exception {
        mockMvc.perform(get(URL).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }

    private static RequestPostProcessor khachHang201() {
        JwtPrincipal principal = new JwtPrincipal(201L, "kh201", List.of(ROLE_KHACH_HANG));
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(ROLE_KHACH_HANG))));
    }
}
