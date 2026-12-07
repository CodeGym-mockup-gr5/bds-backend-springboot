package com.codegym.bds_backend.common.upload;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.codegym.bds_backend.common.exception.BusinessException;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class HinhAnhCloudinaryService {
    private static final long KICH_THUOC_TOI_DA = 5L * 1024 * 1024;
    private static final Set<String> DINH_DANG_HOP_LE = Set.of("image/jpeg", "image/png");

    private final Cloudinary cloudinary;

    public Optional<String> findLoiHinhAnh(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Optional.of("File ảnh không được để trống");
        }
        if (file.getSize() > KICH_THUOC_TOI_DA) {
            return Optional.of("Kích thước mỗi ảnh không được vượt quá 5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !DINH_DANG_HOP_LE.contains(contentType.toLowerCase(Locale.ROOT))) {
            return Optional.of("Chỉ chấp nhận định dạng ảnh JPG, PNG");
        }
        return Optional.empty();
    }

    public String uploadHinhAnh(MultipartFile file, String thuMuc) {
        try {
            Map<?, ?> result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap("folder", thuMuc));
            return (String) result.get("secure_url");
        } catch (IOException e) {
            log.error("Tải ảnh lên Cloudinary thất bại, thư mục {}: {}", thuMuc, e.getMessage());
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Tải ảnh lên hệ thống lưu trữ thất bại");
        }
    }
}
