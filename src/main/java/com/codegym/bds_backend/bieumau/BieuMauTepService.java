package com.codegym.bds_backend.bieumau;

import com.cloudinary.Cloudinary;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import java.io.IOException;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class BieuMauTepService {
    public static final long DUNG_LUONG_TOI_DA = 10L * 1024 * 1024;
    public static final String MSG_THIEU_THONG_TIN = "Chưa nhập đủ thông tin cần thiết";
    public static final String MSG_TEP_KHONG_HOP_LE = "Tệp tin không hợp lệ";

    private static final String THU_MUC_LUU_TRU = "bieu-mau";
    private static final int DO_DAI_TEN_TOI_DA = 60;
    private static final String TEN_MAC_DINH = "bieu-mau";

    private final Cloudinary cloudinary;

    public boolean coTep(MultipartFile tep) {
        return tep != null && !tep.isEmpty();
    }

    public void validateTep(MultipartFile tep) {
        if (!coTep(tep)) {
            throw new BadRequestException(MSG_THIEU_THONG_TIN);
        }
        if (tep.getSize() > DUNG_LUONG_TOI_DA) {
            throw new BadRequestException(MSG_TEP_KHONG_HOP_LE);
        }
        String duoiTep = TepBieuMauUtil.layDuoiTep(tep.getOriginalFilename());
        if (!TepBieuMauUtil.DUOI_TEP_HOP_LE.contains(duoiTep)) {
            throw new BadRequestException(MSG_TEP_KHONG_HOP_LE);
        }
    }

    public String uploadTep(MultipartFile tep) {
        validateTep(tep);
        String duoiTep = TepBieuMauUtil.layDuoiTep(tep.getOriginalFilename());
        String publicId = taoTenTep(tep.getOriginalFilename()) + "." + duoiTep;
        try {
            Map<String, Object> options = Map.of(
                    "resource_type", "raw",
                    "folder", THU_MUC_LUU_TRU,
                    "public_id", publicId,
                    "unique_filename", false,
                    "overwrite", false);
            @SuppressWarnings("unchecked")
            Map<String, Object> ketQua = cloudinary.uploader().upload(tep.getBytes(), options);
            String duongDan = String.valueOf(ketQua.get("secure_url"));
            log.info("Tải tệp biểu mẫu lên Cloudinary thành công: {}", duongDan);
            return duongDan;
        } catch (IOException | RuntimeException e) {
            log.error("Tải tệp biểu mẫu lên Cloudinary thất bại", e);
            throw new BusinessException(
                    HttpStatus.BAD_GATEWAY, "Tải tệp lên thất bại, vui lòng thử lại sau");
        }
    }

    private String taoTenTep(String tenGoc) {
        String tenKhongDuoi = tenGoc == null ? "" : tenGoc;
        int viTriCham = tenKhongDuoi.lastIndexOf('.');
        if (viTriCham > 0) {
            tenKhongDuoi = tenKhongDuoi.substring(0, viTriCham);
        }
        String khongDau = Normalizer.normalize(tenKhongDuoi, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        String slug = khongDau.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > DO_DAI_TEN_TOI_DA) {
            slug = slug.substring(0, DO_DAI_TEN_TOI_DA).replaceAll("-+$", "");
        }
        if (slug.isEmpty()) {
            slug = TEN_MAC_DINH;
        }
        return slug + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
