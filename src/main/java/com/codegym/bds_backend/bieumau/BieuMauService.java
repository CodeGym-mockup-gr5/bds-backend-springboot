package com.codegym.bds_backend.bieumau;

import com.codegym.bds_backend.bieumau.dto.BieuMauRequest;
import com.codegym.bds_backend.bieumau.dto.BieuMauResponse;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.MaHienThi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BieuMauService {
    public static final int KICH_THUOC_TRANG_MAC_DINH = 20;
    public static final int KICH_THUOC_TRANG_TOI_DA = 100;

    private final BieuMauRepository bieuMauRepository;
    private final BieuMauTepService bieuMauTepService;

    public PageResponse<BieuMauResponse> findBieuMau(int page, int size) {
        int trang = Math.max(page, 0);
        int kichThuoc = (size <= 0 || size > KICH_THUOC_TRANG_TOI_DA) ? KICH_THUOC_TRANG_MAC_DINH : size;
        Pageable pageable = PageRequest.of(trang, kichThuoc, Sort.by(Sort.Direction.DESC, "id"));
        Page<BieuMau> ketQua = bieuMauRepository.findAll(pageable);
        return PageResponse.of(ketQua.map(BieuMauResponse::fromEntity));
    }

    public BieuMauResponse findBieuMauById(Long id) {
        return BieuMauResponse.fromEntity(layBieuMau(id));
    }

    @Transactional
    public BieuMauResponse createBieuMau(BieuMauRequest request) {
        String duongDanTep = bieuMauTepService.uploadTep(request.tep());

        BieuMau bieuMau = new BieuMau();
        bieuMau.setTenBieuMau(request.tenBieuMau().trim());
        bieuMau.setNoiDung(chuanHoaNoiDung(request.noiDung()));
        bieuMau.setDuongDanTep(duongDanTep);
        bieuMau = bieuMauRepository.saveAndFlush(bieuMau);
        bieuMau.setMaBm(MaHienThi.format(MaHienThi.BIEU_MAU, bieuMau.getId()));

        log.info("Thêm biểu mẫu id={}", bieuMau.getId());
        return BieuMauResponse.fromEntity(bieuMau);
    }

    @Transactional
    public BieuMauResponse updateBieuMau(Long id, BieuMauRequest request) {
        BieuMau bieuMau = layBieuMau(id);
        boolean thayTep = bieuMauTepService.coTep(request.tep());

        bieuMau.setTenBieuMau(request.tenBieuMau().trim());
        bieuMau.setNoiDung(chuanHoaNoiDung(request.noiDung()));
        if (thayTep) {
            bieuMau.setDuongDanTep(bieuMauTepService.uploadTep(request.tep()));
        }

        log.info("Sửa biểu mẫu id={}, thay tệp={}", id, thayTep);
        return BieuMauResponse.fromEntity(bieuMau);
    }

    @Transactional
    public void deleteBieuMau(Long id) {
        BieuMau bieuMau = bieuMauRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tồn tại dữ liệu để xóa"));
        bieuMauRepository.delete(bieuMau);
        log.info("Xóa biểu mẫu id={}", id);
    }

    private BieuMau layBieuMau(Long id) {
        return bieuMauRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy biểu mẫu với mã " + id));
    }

    private String chuanHoaNoiDung(String noiDung) {
        if (noiDung == null || noiDung.isBlank()) {
            return null;
        }
        return noiDung.trim();
    }
}
