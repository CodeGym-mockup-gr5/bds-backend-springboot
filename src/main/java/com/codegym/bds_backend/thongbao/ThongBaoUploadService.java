package com.codegym.bds_backend.thongbao;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.thongbao.dto.UploadAnhThongBaoResponse;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ThongBaoUploadService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");
    private static final String CLOUDINARY_FOLDER = "thong-bao";

    private final Cloudinary cloudinary;

    public UploadAnhThongBaoResponse uploadAnh(MultipartFile file) {
        validateFile(file);
        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap("folder", CLOUDINARY_FOLDER));
            String secureUrl = (String) result.get("secure_url");
            if (secureUrl == null || secureUrl.isBlank()) {
                throw new BusinessException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Tải ảnh lên hệ thống lưu trữ thất bại");
            }
            return new UploadAnhThongBaoResponse(secureUrl);
        } catch (IOException e) {
            throw new BusinessException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Tải ảnh lên hệ thống lưu trữ thất bại");
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File ảnh không được để trống");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Kích thước ảnh không được vượt quá 5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Chỉ chấp nhận định dạng ảnh JPG, PNG, WEBP");
        }
    }
}
