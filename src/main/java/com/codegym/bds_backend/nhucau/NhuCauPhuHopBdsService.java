package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhucau.dto.BatDongSanNhuCauSummaryResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsPageResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauResponse;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NhuCauPhuHopBdsService {
    private static final int SIZE_TOI_DA = 100;
    private static final int KEEP_TRAILING_EMPTY_PARTS = -1;
    private static final String ID_FIELD = "id";
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("id", "maNc", "dienTichMin", "dienTichMax", "giaMin", "giaMax");

    private final BatDongSanRepository batDongSanRepository;
    private final KhachHangRepository khachHangRepository;
    private final NhuCauRepository nhuCauRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    public NhuCauPhuHopBdsPageResponse findNhuCauPhuHop(
            Long taiKhoanId,
            Long batDongSanId,
            NhuCauPhuHopBdsFilter filter,
            int page,
            int size,
            String sort) {
        TaiKhoan taiKhoan = kiemTraTaiKhoanNhanVienConHieuLuc(taiKhoanId);
        validateBoLoc(filter);
        Pageable pageable = taoPageable(page, size, sort);

        BatDongSan bds = batDongSanRepository.findById(batDongSanId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy bất động sản"));
        if (bds.getKhachHang() == null) {
            throw new NotFoundException("Không tìm thấy bất động sản");
        }
        KhachHang chuSoHuu = khachHangRepository.findById(bds.getKhachHang().getId())
                .orElseThrow(() -> new NotFoundException(
                        "Không tìm thấy khách hàng sở hữu bất động sản"));

        if (filter != null && filter.khachHangId() != null
                && !filter.khachHangId().equals(chuSoHuu.getId())) {
            throw new NotFoundException("Không tìm thấy bất động sản của khách hàng");
        }

        TrangThaiNhuCau trangThaiHieuLuc = resolveTrangThaiHieuLuc(taiKhoan, filter);
        Page<NhuCauResponse> ketQua = nhuCauRepository
                .findAll(NhuCauPhuHopBdsSpecification.filterNhuCauPhuHop(bds, filter, trangThaiHieuLuc), pageable)
                .map(NhuCauResponse::fromEntity);

        BatDongSanNhuCauSummaryResponse bdsSummary = BatDongSanNhuCauSummaryResponse.fromEntity(bds, chuSoHuu);
        log.info("Tài khoản id={} lọc nhu cầu phù hợp cho BĐS id={} ({} kết quả)",
                taiKhoanId, batDongSanId, ketQua.getTotalElements());

        return new NhuCauPhuHopBdsPageResponse(bdsSummary, PageResponse.of(ketQua));
    }

    private TaiKhoan kiemTraTaiKhoanNhanVienConHieuLuc(Long taiKhoanId) {
        if (taiKhoanId == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập");
        }
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuById(taiKhoanId)
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại hoặc không còn hiệu lực"));
        if (taiKhoan.isBiKhoa()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa");
        }
        if (taiKhoan.getNhanVien() == null) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện chức năng này");
        }
        return taiKhoan;
    }

    private static TrangThaiNhuCau resolveTrangThaiHieuLuc(TaiKhoan taiKhoan, NhuCauPhuHopBdsFilter filter) {
        boolean laAdmin = taiKhoan.getNhanVien() != null && taiKhoan.getNhanVien().isLaAdmin();
        if (!laAdmin) {
            return TrangThaiNhuCau.DA_DUYET;
        }
        return (filter != null && filter.trangThai() != null)
                ? filter.trangThai()
                : TrangThaiNhuCau.DA_DUYET;
    }

    private static void validateBoLoc(NhuCauPhuHopBdsFilter filter) {
        if (filter == null) {
            return;
        }
        if (filter.dienTichTu() != null && filter.dienTichTu().compareTo(BigDecimal.ZERO) <= 0) {
            throw BadRequestException.fieldError("dienTichTu", "Diện tích tối thiểu phải lớn hơn 0");
        }
        if (filter.dienTichDen() != null && filter.dienTichDen().compareTo(BigDecimal.ZERO) <= 0) {
            throw BadRequestException.fieldError("dienTichDen", "Diện tích tối đa phải lớn hơn 0");
        }
        if (filter.dienTichTu() != null && filter.dienTichDen() != null
                && filter.dienTichTu().compareTo(filter.dienTichDen()) > 0) {
            throw BadRequestException.fieldError(
                    "dienTichDen", "Diện tích tối đa phải lớn hơn hoặc bằng diện tích tối thiểu");
        }
        if (filter.giaTu() != null && filter.giaTu() <= 0) {
            throw BadRequestException.fieldError("giaTu", "Giá tối thiểu phải lớn hơn 0");
        }
        if (filter.giaDen() != null && filter.giaDen() <= 0) {
            throw BadRequestException.fieldError("giaDen", "Giá tối đa phải lớn hơn 0");
        }
        if (filter.giaTu() != null && filter.giaDen() != null && filter.giaTu() > filter.giaDen()) {
            throw BadRequestException.fieldError(
                    "giaDen", "Giá tối đa phải lớn hơn hoặc bằng giá tối thiểu");
        }
    }

    private static Pageable taoPageable(int page, int size, String sortParam) {
        if (page < 0) {
            throw BadRequestException.fieldError("page", "Số trang phải lớn hơn hoặc bằng 0");
        }
        if (size < 1 || size > SIZE_TOI_DA) {
            throw BadRequestException.fieldError("size", "Kích thước trang phải từ 1 đến 100");
        }
        return PageRequest.of(page, size, buildSort(sortParam));
    }

    private static Sort buildSort(String sortParam) {
        Sort defaultSort = Sort.by(Sort.Direction.DESC, ID_FIELD);
        if (!StringUtils.hasText(sortParam)) {
            return defaultSort;
        }
        String[] parts = sortParam.split(",", KEEP_TRAILING_EMPTY_PARTS);
        String field = parts[0].trim();
        if (parts.length > 2 || !SORTABLE_FIELDS.contains(field)) {
            throw BadRequestException.fieldError("sort", "Tiêu chí sắp xếp không hợp lệ");
        }
        Sort.Direction direction = parts.length == 2 ? parseDirection(parts[1]) : Sort.Direction.ASC;
        Sort sort = Sort.by(direction, field);
        return ID_FIELD.equals(field) ? sort : sort.and(defaultSort);
    }

    private static Sort.Direction parseDirection(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw BadRequestException.fieldError("sort", "Thứ tự sắp xếp không hợp lệ");
        };
    }
}
