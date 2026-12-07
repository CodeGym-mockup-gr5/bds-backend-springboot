package com.codegym.bds_backend.batdongsan;

import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.upload.HinhAnhCloudinaryService;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class BatDongSanUploadService {
    private static final String THU_MUC = "bat-dong-san";

    private final HinhAnhCloudinaryService hinhAnhCloudinaryService;

    public List<String> uploadHinhAnh(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BadRequestException("Vui lòng chọn ít nhất 1 hình ảnh");
        }
        if (files.size() > 10) {
            throw new BadRequestException("Chỉ được tải lên tối đa 10 hình ảnh");
        }

        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            hinhAnhCloudinaryService.findLoiHinhAnh(file).ifPresent(loi -> {
                throw new BadRequestException(loi);
            });
            urls.add(hinhAnhCloudinaryService.uploadHinhAnh(file, THU_MUC));
        }
        return urls;
    }
}
