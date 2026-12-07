package com.codegym.bds_backend.thongbao;

import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.upload.HinhAnhCloudinaryService;
import com.codegym.bds_backend.thongbao.dto.HinhAnhThongBaoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ThongBaoUploadService {
    private static final String THU_MUC = "thong-bao";
    private static final String TRUONG_FILE = "file";

    private final HinhAnhCloudinaryService hinhAnhCloudinaryService;

    public HinhAnhThongBaoResponse uploadHinhAnh(MultipartFile file) {
        hinhAnhCloudinaryService.findLoiHinhAnh(file).ifPresent(loi -> {
            throw BadRequestException.fieldError(TRUONG_FILE, loi);
        });
        return new HinhAnhThongBaoResponse(hinhAnhCloudinaryService.uploadHinhAnh(file, THU_MUC));
    }
}
