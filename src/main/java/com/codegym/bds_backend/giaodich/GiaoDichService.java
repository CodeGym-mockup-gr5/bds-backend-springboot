package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.LikeEscaper;
import com.codegym.bds_backend.giaodich.dto.GiaoDichDetailResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import com.codegym.bds_backend.nhanvien.NhanVien;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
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

    static final String MSG_KHONG_TIM_THAY = "Không tìm thấy giao dịch";
    static final String MSG_KHONG_XOA_THANH_CONG = "Không thể xóa giao dịch đã thành công";
    static final String MSG_KHONG_CO_QUYEN_XOA = "Bạn không có quyền xóa giao dịch này";
    static final String MSG_TAI_KHOAN_KHONG_HOP_LE = "Tài khoản không còn quyền truy cập chức năng này";

    private final GiaoDichRepository giaoDichRepository;
    private final GiaoDichMapper giaoDichMapper;
    private final TaiKhoanRepository taiKhoanRepository;

    /** Signed-in staff as stored in the database, not as written in the token. */
    record NguoiDungNoiBo(Long nhanVienId, boolean laAdmin) {
    }

    /** Newest first; the order is fixed in the native query, so the page request stays unsorted. */
    public PageResponse<GiaoDichListItemResponse> searchGiaoDich(GiaoDichSearchRequest request) {
        NguoiDungNoiBo nguoiDung = xacThucNguoiDungNoiBo();
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? DEFAULT_PAGE_SIZE : request.size();
        String pattern = StringUtils.hasText(request.tuKhoa())
                ? LikeEscaper.containsPattern(request.tuKhoa())
                : null;
        return PageResponse.of(giaoDichRepository
                .searchList(pattern, PageRequest.of(page, size))
                .map(row -> giaoDichMapper.toListItemResponse(row, GiaoDichQuyen.coTheXoa(
                        nguoiDung.laAdmin(),
                        nguoiDung.nhanVienId(),
                        row.getNhanVienId(),
                        row.getTinhTrang() == null ? null : TinhTrangGiaoDich.valueOf(row.getTinhTrang())))));
    }

    /** SRS 5.8.2. The coTheSua and coTheXoa flags follow GiaoDichQuyen for the signed-in staff member. */
    public GiaoDichDetailResponse getGiaoDich(Long id) {
        NguoiDungNoiBo nguoiDung = xacThucNguoiDungNoiBo();
        GiaoDichDetailRow row = giaoDichRepository.findDetailById(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        TinhTrangGiaoDich tinhTrang = row.getTinhTrang() == null ? null
                : TinhTrangGiaoDich.valueOf(row.getTinhTrang());
        return giaoDichMapper.toDetailResponse(
                row,
                GiaoDichQuyen.coTheSua(nguoiDung.laAdmin(), nguoiDung.nhanVienId(), row.getNhanVienId(), tinhTrang),
                GiaoDichQuyen.coTheXoa(nguoiDung.laAdmin(), nguoiDung.nhanVienId(), row.getNhanVienId(), tinhTrang));
    }

    /** Soft delete (Q10, A2). A successful transaction can never be deleted. */
    @Transactional
    public void deleteGiaoDich(Long id) {
        NguoiDungNoiBo nguoiDung = xacThucNguoiDungNoiBo();
        GiaoDich giaoDich = giaoDichRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        if (giaoDich.getTinhTrang() == TinhTrangGiaoDich.THANH_CONG) {
            throw new BusinessException(HttpStatus.CONFLICT, MSG_KHONG_XOA_THANH_CONG);
        }
        // getId() on the lazy reference does not load the row, so a soft-deleted staff member is fine here.
        Long nhanVienGiaoDichId = giaoDich.getNhanVien() == null ? null : giaoDich.getNhanVien().getId();
        boolean coTheXoa = GiaoDichQuyen.coTheXoa(
                nguoiDung.laAdmin(), nguoiDung.nhanVienId(), nhanVienGiaoDichId, giaoDich.getTinhTrang());
        if (!coTheXoa) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_KHONG_CO_QUYEN_XOA);
        }
        giaoDichRepository.delete(giaoDich);
    }

    /**
     * Checks the account in the database on every call, like the customer approval API: the account must still
     * be active, not locked and linked to a staff record. Admin rights come from the staff record, so a staff
     * member who was removed, locked or demoted loses access even while their token is still valid.
     */
    NguoiDungNoiBo xacThucNguoiDungNoiBo() {
        NhanVien nhanVien = Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .map(Authentication::getPrincipal)
                .filter(JwtPrincipal.class::isInstance)
                .map(JwtPrincipal.class::cast)
                .map(JwtPrincipal::userId)
                .flatMap(taiKhoanRepository::findWithChuSoHuuById)
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .filter(taiKhoan -> !taiKhoan.isBiKhoa())
                .map(TaiKhoan::getNhanVien)
                .orElseThrow(() -> new BusinessException(HttpStatus.FORBIDDEN, MSG_TAI_KHOAN_KHONG_HOP_LE));
        return new NguoiDungNoiBo(nhanVien.getId(), nhanVien.isLaAdmin());
    }
}
