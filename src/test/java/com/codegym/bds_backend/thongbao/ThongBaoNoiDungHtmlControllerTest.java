package com.codegym.bds_backend.thongbao;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.exception.GlobalExceptionHandler;
import com.codegym.bds_backend.common.html.HtmlNoiDungSanitizer;
import com.codegym.bds_backend.config.AppProperties;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

class ThongBaoNoiDungHtmlControllerTest {
    private MockMvc mockMvc;
    private ThongBaoRepository thongBaoRepository;
    private TaiKhoanRepository taiKhoanRepository;

    @BeforeEach
    void setUp() {
        thongBaoRepository = mock(ThongBaoRepository.class);
        taiKhoanRepository = mock(TaiKhoanRepository.class);
        ThongBaoHtmlSanitizer sanitizer = new ThongBaoHtmlSanitizer(new HtmlNoiDungSanitizer(
                new AppProperties(null, null, null, new AppProperties.Cloudinary("bds-cloud", "key", "secret"), null)));
        ThongBaoService thongBaoService = new ThongBaoService(
                thongBaoRepository,
                taiKhoanRepository,
                mock(ThongBaoNguoiDungRepository.class),
                mock(ApplicationEventPublisher.class),
                sanitizer);
        ThongBaoController controller = new ThongBaoController(thongBaoService, mock(ThongBaoUploadService.class));

        HandlerMethodArgumentResolver authPrincipalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter,
                                          ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest,
                                          WebDataBinderFactory binderFactory) {
                return new JwtPrincipal(101L, "admin", List.of("ROLE_ADMIN"));
            }
        };

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    @Test
    void createThongBao_rongSauKhiLoc_traVe400TheoTruongNoiDung() throws Exception {
        String json = """
                {
                    "ngay": "2026-11-11",
                    "tenThongBao": "Tiêu đề",
                    "noiDung": "<p><script>alert(1)</script></p><img src=\\"https://evil.com/a.png\\">"
                }
                """;

        mockMvc.perform(post("/api/v1/thong-bao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Xin mời nhập đầy đủ thông tin"))
                .andExpect(jsonPath("$.errors[0].field").value("noiDung"))
                .andExpect(jsonPath("$.errors[0].message").value("Xin mời nhập đầy đủ thông tin"));
        verify(thongBaoRepository, never()).save(any());
        verify(taiKhoanRepository, never()).findWithChuSoHuuById(any());
    }

    @Test
    void createThongBao_chuThuanQua5000KyTu_traVe400TheoTruongNoiDung() throws Exception {
        String noiDung = "<p><strong>" + "x".repeat(5001) + "</strong></p>";
        String json = "{\"ngay\":\"2026-11-11\",\"tenThongBao\":\"Tiêu đề\",\"noiDung\":\"" + noiDung + "\"}";

        mockMvc.perform(post("/api/v1/thong-bao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Nội dung thông báo tối đa 5000 ký tự"))
                .andExpect(jsonPath("$.errors[0].field").value("noiDung"));
        verify(thongBaoRepository, never()).save(any());
    }

    @Test
    void createThongBao_htmlThoQua50000KyTu_traVe400() throws Exception {
        String noiDung = "<p>" + "x".repeat(50001) + "</p>";
        String json = "{\"ngay\":\"2026-11-11\",\"tenThongBao\":\"Tiêu đề\",\"noiDung\":\"" + noiDung + "\"}";

        mockMvc.perform(post("/api/v1/thong-bao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("noiDung"))
                .andExpect(jsonPath("$.errors[0].message").value("Nội dung thông báo quá dài"));
    }

    @Test
    void updateThongBao_rongSauKhiLoc_traVe400TheoTruongNoiDung() throws Exception {
        String json = """
                {"ngay":"2026-11-11","tenThongBao":"Tiêu đề","noiDung":"<div style=\\"x\\"> </div>"}
                """;

        mockMvc.perform(put("/api/v1/thong-bao/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("noiDung"))
                .andExpect(jsonPath("$.message").value("Xin mời nhập đầy đủ thông tin"));
        verify(thongBaoRepository, never()).save(any());
    }
}
