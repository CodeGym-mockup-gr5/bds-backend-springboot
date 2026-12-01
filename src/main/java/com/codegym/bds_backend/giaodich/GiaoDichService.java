package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.auth.CurrentUser;
import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.LikeEscaper;
import com.codegym.bds_backend.giaodich.dto.GiaoDichDetailResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GiaoDichService {

    static final int DEFAULT_PAGE_SIZE = 10;
    static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "ngayGd")
            .and(Sort.by(Sort.Direction.DESC, "id"));

    static final String MSG_KHONG_TIM_THAY = "Không tìm thấy giao dịch";
    static final String MSG_KHONG_XOA_THANH_CONG = "Không thể xóa giao dịch đã thành công";
    static final String MSG_KHONG_CO_QUYEN_XOA = "Bạn không có quyền xóa giao dịch này";

    private final GiaoDichRepository giaoDichRepository;
    private final GiaoDichMapper giaoDichMapper;
    private final CurrentUser currentUser;
    private final NhanVienRepository nhanVienRepository;

    public PageResponse<GiaoDichListItemResponse> searchGiaoDich(GiaoDichSearchRequest request) {
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? DEFAULT_PAGE_SIZE : request.size();
        String pattern = StringUtils.hasText(request.tuKhoa())
                ? LikeEscaper.containsPattern(request.tuKhoa())
                : null;
        boolean laAdmin = currentUser.isAdmin();
        Long nhanVienHienTaiId = findNhanVienHienTaiId().orElse(null);
        return PageResponse.of(giaoDichRepository
                .searchList(pattern, PageRequest.of(page, size, DEFAULT_SORT))
                .map(row -> giaoDichMapper.toListItemResponse(
                        row,
                        GiaoDichQuyen.coTheXoa(laAdmin, nhanVienHienTaiId, row.nhanVienId(), row.tinhTrang()))));
    }

    public GiaoDichDetailResponse getGiaoDich(Long id) {
        GiaoDichDetailRow row = giaoDichRepository.findDetailById(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        boolean laAdmin = currentUser.isAdmin();
        Long nhanVienHienTaiId = findNhanVienHienTaiId().orElse(null);
        return giaoDichMapper.toDetailResponse(
                row,
                GiaoDichQuyen.coTheSua(laAdmin, nhanVienHienTaiId, row.nhanVienId(), row.tinhTrang()),
                GiaoDichQuyen.coTheXoa(laAdmin, nhanVienHienTaiId, row.nhanVienId(), row.tinhTrang()));
    }

    /** Soft delete (Q10, A2). A successful transaction can never be deleted. */
    @Transactional
    public void deleteGiaoDich(Long id) {
        GiaoDich giaoDich = giaoDichRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        if (giaoDich.getTinhTrang() == TinhTrangGiaoDich.THANH_CONG) {
            throw new BusinessException(HttpStatus.CONFLICT, MSG_KHONG_XOA_THANH_CONG);
        }
        // getId() on the lazy reference does not load the row, so a soft-deleted staff member is fine here.
        Long nhanVienGiaoDichId = giaoDich.getNhanVien() == null ? null : giaoDich.getNhanVien().getId();
        boolean coTheXoa = GiaoDichQuyen.coTheXoa(
                currentUser.isAdmin(),
                findNhanVienHienTaiId().orElse(null),
                nhanVienGiaoDichId,
                giaoDich.getTinhTrang());
        if (!coTheXoa) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_KHONG_CO_QUYEN_XOA);
        }
        giaoDichRepository.delete(giaoDich);
    }

    /**
     * Staff record of the signed-in account. To be replaced by CurrentUser.findNhanVienId()
     * once the auth module provides it.
     */
    private Optional<Long> findNhanVienHienTaiId() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(JwtPrincipal.class::isInstance)
                .map(JwtPrincipal.class::cast)
                .map(JwtPrincipal::userId)
                .flatMap(nhanVienRepository::findByTaiKhoanId)
                .map(NhanVien::getId);
    }
}
