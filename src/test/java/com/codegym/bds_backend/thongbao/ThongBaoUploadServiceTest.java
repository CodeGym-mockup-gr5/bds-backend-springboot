package com.codegym.bds_backend.thongbao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.cloudinary.utils.ObjectUtils;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.thongbao.dto.UploadAnhThongBaoResponse;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class ThongBaoUploadServiceTest {

    @Mock
    private Cloudinary cloudinary;

    private ThongBaoUploadService uploadService;

    @BeforeEach
    void setUp() {
        uploadService = new ThongBaoUploadService(cloudinary);
    }

    @Test
    void uploadAnh_hopLe_traVeUrlCloudinary() throws Exception {
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), eq(ObjectUtils.asMap("folder", "thong-bao"))))
                .thenReturn(Map.of("secure_url", "https://res.cloudinary.com/demo/thong-bao/anh.webp"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "anh.webp", "image/webp", new byte[] {1, 2, 3, 4});

        UploadAnhThongBaoResponse response = uploadService.uploadAnh(file);

        assertEquals("https://res.cloudinary.com/demo/thong-bao/anh.webp", response.url());
        verify(uploader).upload(any(byte[].class), eq(ObjectUtils.asMap("folder", "thong-bao")));
    }

    @Test
    void uploadAnh_fileRong_nemBadRequest() {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.png", "image/png", new byte[0]);

        BadRequestException ex = assertThrows(
                BadRequestException.class, () -> uploadService.uploadAnh(emptyFile));
        assertEquals("File ảnh không được để trống", ex.getMessage());
    }

    @Test
    void uploadAnh_qua5MB_nemBadRequest() {
        byte[] largeBytes = new byte[5 * 1024 * 1024 + 1];
        MockMultipartFile largeFile = new MockMultipartFile(
                "file", "large.jpg", "image/jpeg", largeBytes);

        BadRequestException ex = assertThrows(
                BadRequestException.class, () -> uploadService.uploadAnh(largeFile));
        assertEquals("Kích thước ảnh không được vượt quá 5MB", ex.getMessage());
    }

    @Test
    void uploadAnh_saiDinhDang_nemBadRequest() {
        MockMultipartFile svgFile = new MockMultipartFile(
                "file", "evil.svg", "image/svg+xml", "<svg></svg>".getBytes());

        BadRequestException ex = assertThrows(
                BadRequestException.class, () -> uploadService.uploadAnh(svgFile));
        assertEquals("Chỉ chấp nhận định dạng ảnh JPG, PNG, WEBP", ex.getMessage());
    }

    @Test
    void uploadAnh_loiCloudinary_nemBusinessException500() throws Exception {
        Uploader uploader = mock(Uploader.class);
        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), any(Map.class)))
                .thenThrow(new IOException("Network error"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "anh.png", "image/png", new byte[] {1, 2, 3});

        BusinessException ex = assertThrows(
                BusinessException.class, () -> uploadService.uploadAnh(file));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
    }
}
