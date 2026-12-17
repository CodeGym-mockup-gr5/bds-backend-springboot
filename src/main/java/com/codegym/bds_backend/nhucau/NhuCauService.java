package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import com.codegym.bds_backend.nhucau.dto.NhuCauFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauResponse;
import com.codegym.bds_backend.nhucau.dto.ThongKeTrangThaiNhuCauResponse;
import java.util.EnumMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NhuCauService {
    private static final int SIZE_MAC_DINH = 10;
    private static final int SIZE_TOI_DA = 50;
    private static final String MSG_KHONG_TIM_THAY = "Không tìm thấy nhu cầu";
    private static final String MSG_KHONG_CHO_DUYET = "Nhu cầu không ở trạng thái chờ duyệt";
    private static final String MSG_DA_TU_CHOI = "Nhu cầu đã bị từ chối";

    private final NhuCauRepository nhuCauRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PageResponse<NhuCauResponse> findNhuCau(Long taiKhoanId, NhuCauFilter filter, int page, int size) {
        NhuCauFilter filterHieuLuc = laAdmin(taiKhoanId) ? filter : filter.withTrangThai(TrangThaiNhuCau.DA_DUYET);
        Pageable pageable = PageRequest.of(
                Math.max(page, 0), chuanHoaSize(size), Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(nhuCauRepository
                .findAll(NhuCauSpecification.timNhuCau(filterHieuLuc), pageable)
                .map(NhuCauResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public ThongKeTrangThaiNhuCauResponse countNhuCauTheoTrangThai() {
        Map<TrangThaiNhuCau, Long> soLuong = new EnumMap<>(TrangThaiNhuCau.class);
        nhuCauRepository.countNhuCauGroupByTrangThai()
                .forEach(dong -> soLuong.put(dong.trangThai(), dong.soLuong()));
        long choDuyet = soLuong.getOrDefault(TrangThaiNhuCau.CHO_DUYET, 0L);
        long daDuyet = soLuong.getOrDefault(TrangThaiNhuCau.DA_DUYET, 0L);
        long tuChoi = soLuong.getOrDefault(TrangThaiNhuCau.TU_CHOI, 0L);
        return new ThongKeTrangThaiNhuCauResponse(choDuyet + daDuyet + tuChoi, choDuyet, daDuyet, tuChoi);
    }

    @Transactional
    public NhuCauResponse approveNhuCau(Long id, Long nguoiXuLyId) {
        NhuCau nhuCau = findNhuCauChoDuyet(id);
        nhuCau.setTrangThai(TrangThaiNhuCau.DA_DUYET);
        nhuCau.setLyDoTuChoi(null);
        log.info("hanhDong=DUYET doiTuong=NHU_CAU id={} maNc={} nguoiXuLyId={} ketQua=THANH_CONG",
                nhuCau.getId(), nhuCau.getMaNc(), nguoiXuLyId);
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.DUYET_NHU_CAU, "NHU_CAU",
                nhuCau.getId(), "maNc=" + nhuCau.getMaNc()));
        return NhuCauResponse.fromEntity(nhuCau);
    }

    @Transactional
    public NhuCauResponse rejectNhuCau(Long id, String lyDo, Long nguoiXuLyId) {
        NhuCau nhuCau = nhuCauRepository.findForUpdateWithKhachHangById(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        if (nhuCau.getTrangThai() == TrangThaiNhuCau.TU_CHOI) {
            throw new BusinessException(MSG_DA_TU_CHOI);
        }
        nhuCau.setTrangThai(TrangThaiNhuCau.TU_CHOI);
        nhuCau.setLyDoTuChoi(lyDo.trim());
        log.info("hanhDong=TU_CHOI doiTuong=NHU_CAU id={} maNc={} nguoiXuLyId={} ketQua=THANH_CONG",
                nhuCau.getId(), nhuCau.getMaNc(), nguoiXuLyId);
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.TU_CHOI_NHU_CAU, "NHU_CAU",
                nhuCau.getId(), "maNc=" + nhuCau.getMaNc()));
        return NhuCauResponse.fromEntity(nhuCau);
    }

    private NhuCau findNhuCauChoDuyet(Long id) {
        NhuCau nhuCau = nhuCauRepository.findForUpdateWithKhachHangById(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        if (nhuCau.getTrangThai() != TrangThaiNhuCau.CHO_DUYET) {
            throw new BusinessException(MSG_KHONG_CHO_DUYET);
        }
        return nhuCau;
    }

    private boolean laAdmin(Long taiKhoanId) {
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuById(taiKhoanId)
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));
        return taiKhoan.getNhanVien() != null && taiKhoan.getNhanVien().isLaAdmin();
    }

    private static int chuanHoaSize(int size) {
        if (size <= 0) {
            return SIZE_MAC_DINH;
        }
        return Math.min(size, SIZE_TOI_DA);
    }
}
