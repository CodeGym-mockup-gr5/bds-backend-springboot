package com.codegym.bds_backend.thongbao;

import com.codegym.bds_backend.thongbao.dto.ThongBaoPublicResponse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.exception.GlobalExceptionHandler;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.thongbao.dto.CreateThongBaoRequest;
import com.codegym.bds_backend.thongbao.dto.DanhDauTatCaDaDocResponse;
import com.codegym.bds_backend.thongbao.dto.SoChuaDocResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoCuaToiResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoPublicResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoResponse;
import com.codegym.bds_backend.thongbao.dto.UpdateThongBaoRequest;
import com.codegym.bds_backend.thongbao.dto.UploadAnhThongBaoResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

@ExtendWith(MockitoExtension.class)
class ThongBaoControllerTest {
    private MockMvc mockMvc;

    @Mock
    private ThongBaoService thongBaoService;

    @Mock
    private ThongBaoUploadService thongBaoUploadService;

    @InjectMocks
    private ThongBaoController thongBaoController;

    private ThongBaoResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleResponse = new ThongBaoResponse(
                1L,
                LocalDate.of(2026, 10, 1),
                "Lịch nghỉ lễ cuối năm",
                "Trung tâm thông báo lịch nghỉ lễ...",
                101L,
                "Nguyễn Thành Long"
        );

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
        mockMvc = MockMvcBuilders.standaloneSetup(thongBaoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    @Test
    void findThongBao_traVe200VaTrangThongBao() throws Exception {
        PageResponse<ThongBaoResponse> pageResponse = new PageResponse<>(
                List.of(sampleResponse), 0, 10, 1, 1
        );
        when(thongBaoService.findThongBao(any(Pageable.class))).thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/thong-bao")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(1L))
                .andExpect(jsonPath("$.data.content[0].tenThongBao").value("Lịch nghỉ lễ cuối năm"))
                .andExpect(jsonPath("$.data.content[0].nguoiTaoTen").value("Nguyễn Thành Long"));
    }

    @Test
    void findTopThongBaoMoiNhat_congKhai_traVe200VaAnThongTinNguoiTao() throws Exception {
        ThongBaoPublicResponse publicResponse = new ThongBaoPublicResponse(
                1L,
                LocalDate.of(2026, 10, 1),
                "Lịch nghỉ lễ cuối năm",
                "Trung tâm thông báo lịch nghỉ lễ..."
        );
        when(thongBaoService.findTopThongBaoMoiNhat(5)).thenReturn(List.of(publicResponse));

        mockMvc.perform(get("/api/v1/thong-bao/moi-nhat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(1L))
                .andExpect(jsonPath("$.data[0].tenThongBao").value("Lịch nghỉ lễ cuối năm"))
                .andExpect(jsonPath("$.data[0].noiDung").value("Trung tâm thông báo lịch nghỉ lễ..."))
                .andExpect(jsonPath("$.data[0].nguoiTaoId").doesNotExist())
                .andExpect(jsonPath("$.data[0].nguoiTaoTen").doesNotExist());
    }

    @Test
    void findThongBaoById_tonTai_traVe200() throws Exception {
        when(thongBaoService.findThongBaoById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/thong-bao/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L))
                .andExpect(jsonPath("$.data.tenThongBao").value("Lịch nghỉ lễ cuối năm"));
    }

    @Test
    void findThongBaoById_khongTonTai_traVe404() throws Exception {
        when(thongBaoService.findThongBaoById(999L))
                .thenThrow(new NotFoundException("Không tìm thấy thông báo với mã 999"));

        mockMvc.perform(get("/api/v1/thong-bao/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Không tìm thấy thông báo với mã 999"));
    }

    @Test
    void createThongBao_hopLe_traVe201() throws Exception {
        when(thongBaoService.createThongBao(any(CreateThongBaoRequest.class), eq(101L)))
                .thenReturn(sampleResponse);

        String json = """
                {
                    "tenThongBao": "Lịch nghỉ lễ cuối năm",
                    "noiDung": "Trung tâm thông báo lịch nghỉ lễ...",
                    "ngay": "2026-10-01"
                }
                """;

        mockMvc.perform(post("/api/v1/thong-bao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L))
                .andExpect(jsonPath("$.message").value("Thêm thông báo thành công"));
    }

    @Test
    void createThongBao_trongDuLieu_traVe400() throws Exception {
        String json = """
                {
                    "tenThongBao": "",
                    "noiDung": ""
                }
                """;

        mockMvc.perform(post("/api/v1/thong-bao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void updateThongBao_hopLe_traVe200() throws Exception {
        when(thongBaoService.updateThongBao(eq(1L), any(UpdateThongBaoRequest.class)))
                .thenReturn(sampleResponse);

        String json = """
                {
                    "tenThongBao": "Lịch nghỉ lễ cập nhật",
                    "noiDung": "Nội dung cập nhật",
                    "ngay": "2026-10-02"
                }
                """;

        mockMvc.perform(put("/api/v1/thong-bao/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Sửa thông báo thành công"));
    }

    @Test
    void deleteThongBao_hopLe_traVe200() throws Exception {
        doNothing().when(thongBaoService).deleteThongBao(1L);

        mockMvc.perform(delete("/api/v1/thong-bao/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Xóa thành công"));
    }

    @Test
    void findThongBao_sizeVuot100_traVe400() throws Exception {
        mockMvc.perform(get("/api/v1/thong-bao").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Giá trị phân trang không hợp lệ"));
    }

    @Test
    void createThongBao_thieuNgay_traVe400() throws Exception {
        String json = """
                {"tenThongBao":"Tiêu đề","noiDung":"Nội dung"}
                """;
        mockMvc.perform(post("/api/v1/thong-bao")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void createThongBao_noiDungQua50000KyTu_traVe400() throws Exception {
        String longContent = "x".repeat(50001);
        String json = "{\"ngay\":\"2026-11-11\",\"tenThongBao\":\"Tiêu đề\",\"noiDung\":\"" + longContent + "\"}";
        mockMvc.perform(post("/api/v1/thong-bao")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Nội dung thông báo tối đa 50000 ký tự"));
    }

    @Test
    void updateThongBao_thieuNgay_traVe400() throws Exception {
        String json = """
                {"tenThongBao":"Tiêu đề","noiDung":"Nội dung"}
                """;
        mockMvc.perform(put("/api/v1/thong-bao/1")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Chưa nhập đủ thông tin cần thiết"));
    }

    @Test
    void deleteThongBao_khongTonTai_traVe404VoiMessageQuyDinh() throws Exception {
        org.mockito.Mockito.doThrow(new NotFoundException("Không tồn tại dữ liệu để xóa"))
                .when(thongBaoService).deleteThongBao(999L);

        mockMvc.perform(delete("/api/v1/thong-bao/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Không tồn tại dữ liệu để xóa"));
    }

    @Test
    void findThongBaoCuaToi_traVe200() throws Exception {
        ThongBaoCuaToiResponse item = new ThongBaoCuaToiResponse(
                10L,
                1L,
                LocalDate.of(2026, 10, 1),
                "Lịch nghỉ lễ cuối năm",
                "Nội dung",
                "Nguyễn Thành Long",
                false,
                null,
                LocalDateTime.of(2026, 10, 1, 9, 0));
        when(thongBaoService.findThongBaoCuaToi(eq(101L), eq(true), any(Pageable.class)))
                .thenReturn(new PageResponse<>(List.of(item), 0, 10, 1, 1));

        mockMvc.perform(get("/api/v1/thong-bao/cua-toi")
                        .param("page", "0")
                        .param("size", "10")
                        .param("chiChuaDoc", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].thongBaoId").value(1L))
                .andExpect(jsonPath("$.data.content[0].daXem").value(false));
    }

    @Test
    void countChuaDoc_traVe200() throws Exception {
        when(thongBaoService.countChuaDoc(101L)).thenReturn(new SoChuaDocResponse(5L));

        mockMvc.perform(get("/api/v1/thong-bao/chua-doc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.soChuaDoc").value(5));
    }

    @Test
    void markDaDoc_hopLe_traVe200() throws Exception {
        ThongBaoCuaToiResponse item = new ThongBaoCuaToiResponse(
                10L,
                1L,
                LocalDate.of(2026, 10, 1),
                "Lịch nghỉ lễ cuối năm",
                "Nội dung",
                "Nguyễn Thành Long",
                true,
                LocalDateTime.of(2026, 10, 1, 10, 0),
                LocalDateTime.of(2026, 10, 1, 9, 0));
        when(thongBaoService.markDaDoc(1L, 101L)).thenReturn(item);

        mockMvc.perform(patch("/api/v1/thong-bao/1/da-doc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.daXem").value(true))
                .andExpect(jsonPath("$.message").value("Đã đánh dấu thông báo là đã đọc"));
    }

    @Test
    void markDaDoc_khongTonTai_traVe404() throws Exception {
        when(thongBaoService.markDaDoc(999L, 101L))
                .thenThrow(new NotFoundException("Không tìm thấy thông báo"));

        mockMvc.perform(patch("/api/v1/thong-bao/999/da-doc"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Không tìm thấy thông báo"));
    }

    @Test
    void markAllDaDoc_traVe200() throws Exception {
        when(thongBaoService.markAllDaDoc(101L)).thenReturn(new DanhDauTatCaDaDocResponse(3));

        mockMvc.perform(patch("/api/v1/thong-bao/da-doc-tat-ca"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.soDaCapNhat").value(3))
                .andExpect(jsonPath("$.message").value("Đã đánh dấu tất cả thông báo là đã đọc"));
    }

    @Test
    void uploadAnhThongBao_hopLe_traVe200VaUrl() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "anh.png", "image/png", new byte[] {1, 2, 3});
        when(thongBaoUploadService.uploadAnh(any()))
                .thenReturn(new UploadAnhThongBaoResponse("https://res.cloudinary.com/demo/thong-bao/anh.png"));

        mockMvc.perform(multipart("/api/v1/thong-bao/hinh-anh").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.url").value("https://res.cloudinary.com/demo/thong-bao/anh.png"))
                .andExpect(jsonPath("$.message").value("Tải ảnh lên thành công"));
    }
}
