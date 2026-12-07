package com.codegym.bds_backend.thongbao;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.codegym.bds_backend.auth.JwtPrincipal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class ThongBaoUploadControllerTest {
    private static final String URL = "/api/v1/thong-bao/hinh-anh";
    private static final String SECURE_URL = "https://res.cloudinary.com/bds-cloud/image/upload/v1/thong-bao/a.png";

    @MockitoBean
    private Cloudinary cloudinary;

    private final Uploader uploader = mock(Uploader.class);

    private MockMvc mockMvc;

    @BeforeEach
    void setUp(WebApplicationContext context) {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void uploadHinhAnh_adminAnhPng_traVeUrl() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap())).thenReturn(Map.of("secure_url", SECURE_URL));
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2, 3});

        mockMvc.perform(multipart(URL).file(file).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.url", is(SECURE_URL)));
        verify(uploader).upload(any(byte[].class), eq(Map.of("folder", "thong-bao")));
    }

    @Test
    void uploadHinhAnh_saiDinhDang_traVe400TheoTruongFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.gif", "image/gif", new byte[]{1, 2, 3});

        mockMvc.perform(multipart(URL).file(file).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.errors[0].field", is("file")))
                .andExpect(jsonPath("$.errors[0].message", is("Chỉ chấp nhận định dạng ảnh JPG, PNG")));
        verify(cloudinary, never()).uploader();
    }

    @Test
    void uploadHinhAnh_vuot5MB_traVe400TheoTruongFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "a.jpg", "image/jpeg", new byte[5 * 1024 * 1024 + 1]);

        mockMvc.perform(multipart(URL).file(file).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("file")))
                .andExpect(jsonPath("$.errors[0].message", is("Kích thước mỗi ảnh không được vượt quá 5MB")));
        verify(cloudinary, never()).uploader();
    }

    @Test
    void uploadHinhAnh_thieuFile_traVe400TheoTruongFile() throws Exception {
        mockMvc.perform(multipart(URL).with(user("ROLE_NHAN_VIEN", "ROLE_ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("file")));
    }

    @Test
    void uploadHinhAnh_khongPhaiAdmin_traVe403() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2, 3});

        mockMvc.perform(multipart(URL).file(file).with(user("ROLE_NHAN_VIEN")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success", is(false)));
        verify(cloudinary, never()).uploader();
    }

    @Test
    void uploadHinhAnh_chuaDangNhap_traVe401() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2, 3});

        mockMvc.perform(multipart(URL).file(file))
                .andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor user(String... roles) {
        List<String> danhSachVaiTro = List.of(roles);
        JwtPrincipal principal = new JwtPrincipal(1L, "user1", danhSachVaiTro);
        return authentication(new UsernamePasswordAuthenticationToken(
                principal, null, danhSachVaiTro.stream().map(SimpleGrantedAuthority::new).toList()));
    }
}
