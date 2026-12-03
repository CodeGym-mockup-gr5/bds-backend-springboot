package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.LikeEscaper;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.giaodich.dto.CreateGiaoDichRequest;
import com.codegym.bds_backend.giaodich.dto.GiaoDichDetailResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GiaoDichService {

    static final int DEFAULT_PAGE_SIZE = 10;
    static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    static final String MSG_KHONG_TIM_THAY = "Không tìm thấy giao dịch";
    static final String MSG_KHONG_XOA_THANH_CONG = "Không thể xóa giao dịch đã thành công";
    static final String MSG_KHONG_CO_QUYEN_XOA = "Bạn không có quyền xóa giao dịch này";
    static final String MSG_TAI_KHOAN_KHONG_HOP_LE = "Tài khoản không còn quyền truy cập chức năng này";
    static final String MSG_BEN_MUA_KHONG_HOP_LE = "Bên mua không hợp lệ. Xin mời nhập lại";
    static final String MSG_BEN_BAN_KHONG_HOP_LE = "Bên bán không hợp lệ. Xin mời nhập lại";
    static final String MSG_BDS_KHONG_HOP_LE = "Mã bất động sản không hợp lệ. Xin mời nhập lại";
    static final String MSG_BDS_DA_BAN = "Bất động sản đã bán, không thể tạo giao dịch mới";
    static final String MSG_SO_TIEN_DUONG = "Số tiền phải lớn hơn 0. Xin mời nhập lại";
    static final String MSG_NHAN_VIEN_KHONG_HOP_LE = "Nhân viên không hợp lệ. Xin mời chọn lại";
    static final String MSG_CHI_TAO_CHO_MINH = "Nhân viên chỉ được tạo giao dịch cho chính mình";

    private final GiaoDichRepository giaoDichRepository;
    private final GiaoDichMapper giaoDichMapper;
    private final TaiKhoanRepository taiKhoanRepository;
    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;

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

    /**
     * SRS 5.8.3. Staff create transactions for themselves; Admin may pick the staff member (A1).
     * The seller must own the property and the buyer must be an approved buying customer other than the seller.
     * A sold property cannot get a new transaction (D3). When created as Thành công, the property becomes
     * Đã bán and its other transactions in progress fail (E4); the property row is locked meanwhile.
     */
    @Transactional
    public GiaoDichDetailResponse createGiaoDich(CreateGiaoDichRequest request) {
        NguoiDungNoiBo nguoiDung = xacThucNguoiDungNoiBo();
        NhanVien nhanVien = chonNhanVienGiaoDich(nguoiDung, request.nhanVienId());

        BatDongSan batDongSan = giaoDichRepository.findBatDongSanForUpdate(request.maBds().trim())
                .orElseThrow(() -> BadRequestException.fieldError("maBds", MSG_BDS_KHONG_HOP_LE));
        if (batDongSan.getTinhTrang() == TinhTrangBds.DA_BAN) {
            throw BadRequestException.fieldError("maBds", MSG_BDS_DA_BAN);
        }
        KhachHang benBan = khachHangRepository.findById(request.khBanId())
                .filter(kh -> batDongSan.getKhachHang() != null
                        && kh.getId().equals(batDongSan.getKhachHang().getId()))
                .orElseThrow(() -> BadRequestException.fieldError("khBanId", MSG_BEN_BAN_KHONG_HOP_LE));
        KhachHang benMua = khachHangRepository.findById(request.khMuaId())
                // trangThaiDuyet only concerns the right to post properties for sale, not buying.
                .filter(KhachHang::isLaKhMua)
                .filter(kh -> !kh.getId().equals(benBan.getId()))
                .orElseThrow(() -> BadRequestException.fieldError("khMuaId", MSG_BEN_MUA_KHONG_HOP_LE));
        BigDecimal soTien = new BigDecimal(request.soTien());
        if (soTien.signum() <= 0) {
            throw BadRequestException.fieldError("soTien", MSG_SO_TIEN_DUONG);
        }
        // Checked against Vietnam's date, not the server's, so early-morning "today" is not rejected on UTC hosts.
        if (request.ngayGd().isAfter(LocalDate.now(MUI_GIO_VN))) {
            throw BadRequestException.fieldError("ngayGd", CreateGiaoDichRequest.MSG_NGAY_GD);
        }

        GiaoDich giaoDich = new GiaoDich();
        giaoDich.setNhanVien(nhanVien);
        giaoDich.setKhMua(benMua);
        giaoDich.setKhBan(benBan);
        giaoDich.setBatDongSan(batDongSan);
        giaoDich.setMoTa(StringUtils.hasText(request.moTa()) ? request.moTa().trim() : null);
        giaoDich.setSoTien(soTien);
        giaoDich.setNgayGd(request.ngayGd());
        giaoDich.setTyLeHoaHong(request.tyLeHoaHong());
        giaoDich.setTinhTrang(request.tinhTrang() == null ? TinhTrangGiaoDich.DANG_XU_LY : request.tinhTrang());
        GiaoDich saved = giaoDichRepository.saveAndFlush(giaoDich);
        saved.setMaGd(MaHienThi.format(MaHienThi.GIAO_DICH, saved.getId()));

        if (saved.getTinhTrang() == TinhTrangGiaoDich.THANH_CONG) {
            batDongSan.setTinhTrang(TinhTrangBds.DA_BAN);
            giaoDichRepository.markOtherInProgressAsFailed(
                    batDongSan.getId(), saved.getId(), TinhTrangGiaoDich.DANG_XU_LY, TinhTrangGiaoDich.THAT_BAI);
        }
        giaoDichRepository.flush();
        log.info("Nhân viên {} tạo giao dịch {} cho BĐS {}", nguoiDung.nhanVienId(), saved.getMaGd(),
                batDongSan.getMaBds());
        return getGiaoDich(saved.getId());
    }

    private NhanVien chonNhanVienGiaoDich(NguoiDungNoiBo nguoiDung, Long nhanVienId) {
        if (nhanVienId == null || nhanVienId.equals(nguoiDung.nhanVienId())) {
            return nhanVienRepository.getReferenceById(nguoiDung.nhanVienId());
        }
        if (!nguoiDung.laAdmin()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_CHI_TAO_CHO_MINH);
        }
        return nhanVienRepository.findById(nhanVienId)
                .orElseThrow(() -> BadRequestException.fieldError("nhanVienId", MSG_NHAN_VIEN_KHONG_HOP_LE));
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
