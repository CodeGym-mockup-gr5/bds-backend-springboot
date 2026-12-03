package com.codegym.bds_backend.bieumau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class BieuMauTepServiceTest {
    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    @InjectMocks
    private BieuMauTepService bieuMauTepService;

    private MockMultipartFile tepHopLe(String ten) {
        return new MockMultipartFile("tep", ten, "application/octet-stream", new byte[] {1, 2, 3});
    }

    @Test
    void validateTep_thieuTepThiBaoChuaNhapDu() {
        BadRequestException loi = assertThrows(BadRequestException.class, () -> bieuMauTepService.validateTep(null));
        assertEquals("Chưa nhập đủ thông tin cần thiết", loi.getMessage());

        MockMultipartFile rong = new MockMultipartFile("tep", "a.pdf", "application/pdf", new byte[0]);
        assertThrows(BadRequestException.class, () -> bieuMauTepService.validateTep(rong));
    }

    @Test
    void validateTep_duoiKhongChoPhepThiBaoTepKhongHopLe() {
        BadRequestException loi = assertThrows(BadRequestException.class,
                () -> bieuMauTepService.validateTep(tepHopLe("virus.exe")));
        assertEquals("Tệp tin không hợp lệ", loi.getMessage());
        assertThrows(BadRequestException.class, () -> bieuMauTepService.validateTep(tepHopLe("khongduoi")));
    }

    @Test
    void validateTep_vuotQua10MBThiBaoTepKhongHopLe() {
        byte[] lon = new byte[(int) BieuMauTepService.DUNG_LUONG_TOI_DA + 1];
        MockMultipartFile tep = new MockMultipartFile("tep", "lon.pdf", "application/pdf", lon);

        BadRequestException loi = assertThrows(BadRequestException.class, () -> bieuMauTepService.validateTep(tep));

        assertEquals("Tệp tin không hợp lệ", loi.getMessage());
    }

    @Test
    void validateTep_chapNhanPdfDocDocxXlsXlsxKhongPhanBietHoaThuong() {
        for (String ten : new String[] {"a.pdf", "a.DOC", "a.docx", "a.Xls", "a.xlsx"}) {
            bieuMauTepService.validateTep(tepHopLe(ten));
        }
    }

    @Test
    void coTep_phanBietCoVaKhongCoTep() {
        assertFalse(bieuMauTepService.coTep(null));
        assertTrue(bieuMauTepService.coTep(tepHopLe("a.pdf")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void uploadTep_guiLenCloudinaryDangRawVaTraVeDuongDan() throws IOException {
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of("secure_url", "https://res.cloudinary.com/x.docx"));

        String duongDan = bieuMauTepService.uploadTep(tepHopLe("Hợp đồng đặt cọc.docx"));

        assertEquals("https://res.cloudinary.com/x.docx", duongDan);
        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(uploader).upload(any(), captor.capture());
        Map<String, Object> tuyChon = captor.getValue();
        assertEquals("raw", tuyChon.get("resource_type"));
        assertEquals("bieu-mau", tuyChon.get("folder"));
        String publicId = (String) tuyChon.get("public_id");
        assertTrue(publicId.matches("hop-dong-dat-coc-[0-9a-f]{8}\\.docx"), publicId);
    }

    @Test
    void uploadTep_loiCloudinaryThiNemBadGateway() throws IOException {
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(), anyMap())).thenThrow(new IOException("mất kết nối"));

        BusinessException loi = assertThrows(BusinessException.class,
                () -> bieuMauTepService.uploadTep(tepHopLe("a.pdf")));

        assertEquals(HttpStatus.BAD_GATEWAY, loi.getStatus());
    }
}
