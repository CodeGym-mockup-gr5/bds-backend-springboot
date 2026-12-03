package com.codegym.bds_backend.bieumau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codegym.bds_backend.bieumau.dto.BieuMauRequest;
import com.codegym.bds_backend.bieumau.dto.BieuMauResponse;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.GlobalExceptionHandler;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class BieuMauControllerTest {
    private static final String URL = "/api/v1/bieu-mau";

    private MockMvc mockMvc;

    @Mock
    private BieuMauService bieuMauService;

    @InjectMocks
    private BieuMauController bieuMauController;

    private BieuMauResponse sampleResponse;
    private MockMultipartFile tep;

    @BeforeEach
    void setUp() {
        sampleResponse = new BieuMauResponse(
                1L, "HS001", "Hợp đồng môi giới", "Mẫu hợp đồng",
                "https://res.cloudinary.com/demo/raw/upload/bieu-mau/hop-dong-1a2b3c4d.docx",
                "hop-dong.docx", "DOCX");
        tep = new MockMultipartFile("tep", "hop-dong.docx", "application/octet-stream", new byte[] {1, 2});
        mockMvc = MockMvcBuilders.standaloneSetup(bieuMauController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void findBieuMau_traVe200VaTrang() throws Exception {
        when(bieuMauService.findBieuMau(0, 20))
                .thenReturn(new PageResponse<>(List.of(sampleResponse), 0, 20, 1, 1));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.content[0].maBm").value("HS001"))
                .andExpect(jsonPath("$.data.content[0].loaiTep").value("DOCX"));
    }

    @Test
    void findBieuMauById_khongTonTaiTra404() throws Exception {
        when(bieuMauService.findBieuMauById(9L)).thenThrow(new NotFoundException("Không tìm thấy biểu mẫu với mã 9"));

        mockMvc.perform(get(URL + "/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void createBieuMau_thanhCongTra201VaThongDiepDung() throws Exception {
        when(bieuMauService.createBieuMau(any(BieuMauRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(multipart(URL).file(tep).param("tenBieuMau", "Hợp đồng môi giới").param("noiDung", "Mẫu"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Thêm hồ sơ biểu mẫu thành công"))
                .andExpect(jsonPath("$.data.maBm").value("HS001"));

        ArgumentCaptor<BieuMauRequest> captor = ArgumentCaptor.forClass(BieuMauRequest.class);
        verify(bieuMauService).createBieuMau(captor.capture());
        assertEquals("Hợp đồng môi giới", captor.getValue().tenBieuMau());
        assertEquals("hop-dong.docx", captor.getValue().tep().getOriginalFilename());
    }

    @Test
    void createBieuMau_thieuTenTra400ChuaNhapDu() throws Exception {
        mockMvc.perform(multipart(URL).file(tep).param("tenBieuMau", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Chưa nhập đủ thông tin cần thiết"));
    }

    @Test
    void createBieuMau_noiDungQua5000KyTuTra400() throws Exception {
        mockMvc.perform(multipart(URL).file(tep).param("tenBieuMau", "Mẫu").param("noiDung", "a".repeat(5001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Nội dung không được vượt quá 5000 ký tự"));
    }

    @Test
    void createBieuMau_tepKhongHopLeTra400() throws Exception {
        when(bieuMauService.createBieuMau(any(BieuMauRequest.class)))
                .thenThrow(new BadRequestException("Tệp tin không hợp lệ"));

        mockMvc.perform(multipart(URL).file(tep).param("tenBieuMau", "Mẫu"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tệp tin không hợp lệ"));
    }

    @Test
    void updateBieuMau_khongGuiTepVanThanhCong() throws Exception {
        when(bieuMauService.updateBieuMau(eq(1L), any(BieuMauRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(multipart(HttpMethod.PUT, URL + "/1").param("tenBieuMau", "Tên mới"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Sửa hồ sơ biểu mẫu thành công"));
    }

    @Test
    void deleteBieuMau_thanhCongTraThongDiepDung() throws Exception {
        mockMvc.perform(delete(URL + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Xóa thành công"));

        verify(bieuMauService).deleteBieuMau(1L);
    }

    @Test
    void deleteBieuMau_khongTonTaiTra404() throws Exception {
        doThrow(new NotFoundException("Không tồn tại dữ liệu để xóa")).when(bieuMauService).deleteBieuMau(99L);

        mockMvc.perform(delete(URL + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tồn tại dữ liệu để xóa"));
    }

    @Test
    void phanQuyen_docChoAdminVaNhanVienConGhiChiAdmin() throws NoSuchMethodException {
        String docGhi = "hasAnyRole('ADMIN', 'NHAN_VIEN')";
        String chiAdmin = "hasRole('ADMIN')";

        assertEquals(docGhi, quyen("findBieuMau", int.class, int.class));
        assertEquals(docGhi, quyen("findBieuMauById", Long.class));
        assertEquals(chiAdmin, quyen("createBieuMau", BieuMauRequest.class));
        assertEquals(chiAdmin, quyen("updateBieuMau", Long.class, BieuMauRequest.class));
        assertEquals(chiAdmin, quyen("deleteBieuMau", Long.class));
    }

    private String quyen(String tenHam, Class<?>... kieuThamSo) throws NoSuchMethodException {
        Method method = BieuMauController.class.getMethod(tenHam, kieuThamSo);
        return method.getAnnotation(PreAuthorize.class).value();
    }
}
