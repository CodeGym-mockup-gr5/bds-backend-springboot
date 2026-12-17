package com.codegym.bds_backend.nhatky;

import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.LikeEscaper;
import com.codegym.bds_backend.nhatky.dto.NhatKyResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NhatKyService {
    private static final int SIZE_TOI_DA = 100;

    private final NhatKyHoatDongRepository nhatKyHoatDongRepository;

    @Transactional
    public void saveNhatKy(NhatKyEvent event) {
        if (nhatKyHoatDongRepository.existsByEventId(event.eventId())) {
            log.info("Bỏ qua nhật ký trùng eventId={}", event.eventId());
            return;
        }
        NhatKyHoatDong nhatKy = new NhatKyHoatDong();
        nhatKy.setEventId(event.eventId());
        nhatKy.setThoiDiem(event.thoiDiem());
        nhatKy.setTaiKhoanId(event.taiKhoanId());
        nhatKy.setTenDangNhap(event.tenDangNhap());
        nhatKy.setVaiTro(event.vaiTro());
        nhatKy.setHanhDong(event.hanhDong());
        nhatKy.setDoiTuong(event.doiTuong());
        nhatKy.setDoiTuongId(event.doiTuongId());
        nhatKy.setMoTa(event.moTa());
        nhatKy.setRequestId(event.requestId());
        nhatKyHoatDongRepository.save(nhatKy);
    }

    public PageResponse<NhatKyResponse> findNhatKy(HanhDongNhatKy hanhDong, LocalDate tuNgay, LocalDate denNgay,
            String tuKhoa, int page, int size) {
        if (page < 0) {
            throw BadRequestException.fieldError("page", "Số trang phải lớn hơn hoặc bằng 0");
        }
        if (size < 1 || size > SIZE_TOI_DA) {
            throw BadRequestException.fieldError("size", "Kích thước trang phải từ 1 đến 100");
        }
        if (tuNgay != null && denNgay != null && tuNgay.isAfter(denNgay)) {
            throw BadRequestException.fieldError("denNgay", "Đến ngày phải sau hoặc bằng từ ngày");
        }
        LocalDateTime tuThoiDiem = tuNgay == null ? null : tuNgay.atStartOfDay();
        LocalDateTime denTruocThoiDiem = denNgay == null ? null : denNgay.plusDays(1).atStartOfDay();
        String mauTuKhoa = StringUtils.hasText(tuKhoa) ? LikeEscaper.containsPattern(tuKhoa) : null;
        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "thoiDiem").and(Sort.by(Sort.Direction.DESC, "id")));
        return PageResponse.of(nhatKyHoatDongRepository
                .findNhatKy(hanhDong, tuThoiDiem, denTruocThoiDiem, mauTuKhoa, pageable)
                .map(NhatKyResponse::fromEntity));
    }
}
