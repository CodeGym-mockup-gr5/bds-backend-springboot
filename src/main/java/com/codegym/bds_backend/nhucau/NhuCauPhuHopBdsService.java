package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.goiy.ChamDiemGoiY;
import com.codegym.bds_backend.goiy.DuLieuBdsChamDiem;
import com.codegym.bds_backend.goiy.DuLieuNhuCauChamDiem;
import com.codegym.bds_backend.goiy.KetQuaChamDiem;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhucau.dto.BatDongSanNhuCauSummaryResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsItemResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsPageResponse;
import com.codegym.bds_backend.nhucau.dto.NhuCauResponse;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageImpl;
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
    static final String MSG_KHONG_TIM_THAY_BDS = "Không tìm thấy bất động sản";
    static final String MSG_BDS_DA_BAN = "Bất động sản đã bán";

    private static final int SIZE_TOI_DA = 100;
    private static final int KEEP_TRAILING_EMPTY_PARTS = -1;
    private static final String DEFAULT_SORT_FIELD = "diemPhuHop";
    private static final String ID_FIELD = "id";
    private static final Set<String> SORTABLE_FIELDS = Set.of(
            "diemPhuHop", "id", "maNc", "dienTichMin", "dienTichMax", "giaMin", "giaMax");

    private static final Comparator<NhuCauPhuHopBdsItemResponse> DEFAULT_COMPARATOR = Comparator
            .comparingInt(NhuCauPhuHopBdsItemResponse::diemPhuHop).reversed()
            .thenComparing(item -> item.nhuCau().id(), Comparator.nullsLast(Comparator.reverseOrder()));

    private final BatDongSanRepository batDongSanRepository;
    private final KhachHangRepository khachHangRepository;
    private final NhuCauRepository nhuCauRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    public NhuCauPhuHopBdsPageResponse findNhuCauPhuHop(
            Long taiKhoanId,
            Long batDongSanId,
            int page,
            int size,
            String sort) {
        kiemTraTaiKhoanNhanVienConHieuLuc(taiKhoanId);
        Pageable pageable = taoPageable(page, size, sort);

        BatDongSan bds = batDongSanRepository.findById(batDongSanId)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY_BDS));
        if (bds.getKhachHang() == null) {
            throw new NotFoundException(MSG_KHONG_TIM_THAY_BDS);
        }
        KhachHang chuSoHuu = khachHangRepository.findById(bds.getKhachHang().getId())
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY_BDS));

        if (bds.getTinhTrang() == TinhTrangBds.DA_BAN) {
            throw new BusinessException(MSG_BDS_DA_BAN);
        }

        List<NhuCau> ungVien = nhuCauRepository.findAll(NhuCauPhuHopBdsSpecification.filterNhuCauPhuHopSoBo(bds));
        DuLieuBdsChamDiem duLieuBds = toDuLieuChamDiem(bds);
        Comparator<NhuCauPhuHopBdsItemResponse> comparator = buildComparator(pageable.getSort());

        List<NhuCauPhuHopBdsItemResponse> daChamDiem = ungVien.stream()
                .map(nhuCau -> chamDiemNhuCau(nhuCau, duLieuBds))
                .flatMap(Optional::stream)
                .sorted(comparator)
                .toList();

        List<NhuCauPhuHopBdsItemResponse> trangHienTai = catTrang(daChamDiem, pageable);
        PageImpl<NhuCauPhuHopBdsItemResponse> ketQua = new PageImpl<>(trangHienTai, pageable, daChamDiem.size());

        BatDongSanNhuCauSummaryResponse bdsSummary = BatDongSanNhuCauSummaryResponse.fromEntity(bds, chuSoHuu);
        log.info("Tài khoản id={} lọc nhu cầu phù hợp cho BĐS id={}: sơ bộ {} nhu cầu, đạt ngưỡng {} nhu cầu",
                taiKhoanId, batDongSanId, ungVien.size(), daChamDiem.size());

        return new NhuCauPhuHopBdsPageResponse(bdsSummary, PageResponse.of(ketQua));
    }

    private Optional<NhuCauPhuHopBdsItemResponse> chamDiemNhuCau(NhuCau nhuCau, DuLieuBdsChamDiem duLieuBds) {
        if (nhuCau.getDienTichMin() == null
                || nhuCau.getDienTichMax() == null
                || nhuCau.getDienTichMin().signum() <= 0
                || nhuCau.getDienTichMax().signum() <= 0) {
            return Optional.empty();
        }
        Optional<KetQuaChamDiem> ketQua = ChamDiemGoiY.scoreBatDongSan(toDuLieuChamDiem(nhuCau), duLieuBds);
        return ketQua
                .filter(diem -> diem.diemPhuHop() >= ChamDiemGoiY.DIEM_TOI_THIEU)
                .map(diem -> new NhuCauPhuHopBdsItemResponse(
                        NhuCauResponse.fromEntity(nhuCau),
                        diem.diemPhuHop(),
                        diem.lyDo()));
    }

    private static List<NhuCauPhuHopBdsItemResponse> catTrang(
            List<NhuCauPhuHopBdsItemResponse> danhSach, Pageable pageable) {
        long offset = pageable.getOffset();
        if (offset >= danhSach.size()) {
            return List.of();
        }
        int start = (int) offset;
        int end = (int) Math.min(offset + pageable.getPageSize(), danhSach.size());
        return danhSach.subList(start, end);
    }

    private static DuLieuNhuCauChamDiem toDuLieuChamDiem(NhuCau nhuCau) {
        return new DuLieuNhuCauChamDiem(
                nhuCau.getViTri(),
                nhuCau.getDienTichMin(),
                nhuCau.getDienTichMax(),
                toBigDecimal(nhuCau.getGiaMin()),
                toBigDecimal(nhuCau.getGiaMax()));
    }

    private static DuLieuBdsChamDiem toDuLieuChamDiem(BatDongSan bds) {
        return new DuLieuBdsChamDiem(bds.getViTri(), bds.getDienTich(), bds.getGia());
    }

    private static BigDecimal toBigDecimal(Long giaTri) {
        return giaTri == null ? null : BigDecimal.valueOf(giaTri);
    }

    private void kiemTraTaiKhoanNhanVienConHieuLuc(Long taiKhoanId) {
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
        Sort defaultSort = Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD)
                .and(Sort.by(Sort.Direction.DESC, ID_FIELD));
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
        if (DEFAULT_SORT_FIELD.equals(field)) {
            return sort.and(Sort.by(Sort.Direction.DESC, ID_FIELD));
        }
        return ID_FIELD.equals(field) ? sort : sort.and(defaultSort);
    }

    private static Sort.Direction parseDirection(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw BadRequestException.fieldError("sort", "Thứ tự sắp xếp không hợp lệ");
        };
    }

    private static Comparator<NhuCauPhuHopBdsItemResponse> buildComparator(Sort sort) {
        if (sort == null || sort.isUnsorted()) {
            return DEFAULT_COMPARATOR;
        }
        Sort.Order order = sort.iterator().next();
        Comparator<NhuCauPhuHopBdsItemResponse> primary = switch (order.getProperty()) {
            case "diemPhuHop" -> order.isAscending()
                    ? Comparator.comparingInt(NhuCauPhuHopBdsItemResponse::diemPhuHop)
                    : Comparator.comparingInt(NhuCauPhuHopBdsItemResponse::diemPhuHop).reversed();
            case "id" -> comparingComparable(item -> item.nhuCau().id(), order.isAscending());
            case "maNc" -> comparingComparable(item -> item.nhuCau().maNc(), order.isAscending());
            case "dienTichMin" -> comparingComparable(item -> item.nhuCau().dienTichMin(), order.isAscending());
            case "dienTichMax" -> comparingComparable(item -> item.nhuCau().dienTichMax(), order.isAscending());
            case "giaMin" -> comparingComparable(item -> item.nhuCau().giaMin(), order.isAscending());
            case "giaMax" -> comparingComparable(item -> item.nhuCau().giaMax(), order.isAscending());
            default -> DEFAULT_COMPARATOR;
        };
        return primary.thenComparing(DEFAULT_COMPARATOR);
    }

    private static <T, U extends Comparable<? super U>> Comparator<T> comparingComparable(
            java.util.function.Function<T, U> extractor, boolean ascending) {
        Comparator<U> inner = ascending ? Comparator.naturalOrder() : Comparator.reverseOrder();
        return Comparator.comparing(extractor, Comparator.nullsLast(inner));
    }
}
