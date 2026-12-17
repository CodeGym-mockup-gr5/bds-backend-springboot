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
import com.codegym.bds_backend.giaodich.dto.GiaoDichRequest;
import com.codegym.bds_backend.goiy.BdsMoiEvent;
import com.codegym.bds_backend.goiy.LyDoBdsMoi;
import com.codegym.bds_backend.giaodich.dto.GiaoDichDetailResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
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
    static final String MSG_BDS_DA_BAN = "Bất động sản đã bán. Xin mời chọn bất động sản khác";
    static final String MSG_SO_TIEN_DUONG = "Số tiền phải lớn hơn 0. Xin mời nhập lại";
    static final String MSG_NHAN_VIEN_KHONG_HOP_LE = "Nhân viên không hợp lệ. Xin mời chọn lại";
    static final String MSG_CHI_TAO_CHO_MINH = "Chỉ Admin được chọn nhân viên khác cho giao dịch";
    static final String MSG_KHONG_CO_QUYEN_SUA = "Bạn không có quyền sửa giao dịch này";
    static final String MSG_KHOANG_NGAY = "Đến ngày phải bằng hoặc sau Từ ngày";

    private final GiaoDichRepository giaoDichRepository;
    private final GiaoDichMapper giaoDichMapper;
    private final TaiKhoanRepository taiKhoanRepository;
    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final ApplicationEventPublisher eventPublisher;

    /** Signed-in staff as stored in the database, not as written in the token. */
    record NguoiDungNoiBo(Long nhanVienId, boolean laAdmin) {
    }

    /**
     * Newest first; the order is fixed in the native query, so the page request stays unsorted.
     * Optional filters: keyword, status and an inclusive transaction date range.
     */
    public PageResponse<GiaoDichListItemResponse> searchGiaoDich(GiaoDichSearchRequest request) {
        NguoiDungNoiBo nguoiDung = xacThucNguoiDungNoiBo();
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? DEFAULT_PAGE_SIZE : request.size();
        String pattern = StringUtils.hasText(request.tuKhoa())
                ? LikeEscaper.containsPattern(request.tuKhoa())
                : null;
        if (request.tuNgay() != null && request.denNgay() != null && request.denNgay().isBefore(request.tuNgay())) {
            throw BadRequestException.fieldError("denNgay", MSG_KHOANG_NGAY);
        }
        String tinhTrang = request.tinhTrang() == null ? null : request.tinhTrang().name();
        return PageResponse.of(giaoDichRepository
                .searchList(pattern, tinhTrang, request.tuNgay(), request.denNgay(), PageRequest.of(page, size))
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
     * A sold property cannot get a new transaction (D3). When created as Thành công, the property becomes
     * Đã bán and its other transactions in progress fail (E4); the property row is locked meanwhile.
     */
    @Transactional
    public GiaoDichDetailResponse createGiaoDich(GiaoDichRequest request) {
        NguoiDungNoiBo nguoiDung = xacThucNguoiDungNoiBo();
        NhanVien nhanVien = chonNhanVienGiaoDich(nguoiDung, request.nhanVienId(), null);
        BatDongSan batDongSan = khoaBatDongSan(request.maBds());
        if (batDongSan.getTinhTrang() == TinhTrangBds.DA_BAN) {
            throw BadRequestException.fieldError("maBds", MSG_BDS_DA_BAN);
        }

        GiaoDich giaoDich = new GiaoDich();
        giaoDich.setNhanVien(nhanVien);
        ganDuLieu(giaoDich, request, batDongSan);
        giaoDich.setTinhTrang(request.tinhTrang() == null ? TinhTrangGiaoDich.DANG_XU_LY : request.tinhTrang());
        GiaoDich saved = giaoDichRepository.saveAndFlush(giaoDich);
        saved.setMaGd(MaHienThi.format(MaHienThi.GIAO_DICH, saved.getId()));

        if (saved.getTinhTrang() == TinhTrangGiaoDich.THANH_CONG) {
            banBatDongSan(batDongSan, saved);
        }
        giaoDichRepository.flush();
        log.info("hanhDong=TAO doiTuong=GIAO_DICH id={} maGd={} maBds={} soTien={} tinhTrang={} nhanVienId={} "
                        + "ketQua=THANH_CONG", saved.getId(), saved.getMaGd(), batDongSan.getMaBds(),
                saved.getSoTien(), saved.getTinhTrang(), nguoiDung.nhanVienId());
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.TAO_GIAO_DICH, "GIAO_DICH",
                saved.getId(), moTaGiaoDich(saved.getMaGd(), batDongSan.getMaBds(), saved.getTinhTrang())));
        return getGiaoDich(saved.getId());
    }

    /**
     * SRS 5.8.4. Same checks as create. Admin may edit every transaction; staff only their own while it is
     * in progress (A1, E2), and only Admin may hand it to another staff member. Status rules:
     * leaving Thành công, or moving a successful transaction to another property, puts the old property back to
     * Có sẵn (E3); becoming Thành công sells the property and fails its other transactions in progress (E4).
     * The transaction row and the chosen property row are locked meanwhile.
     */
    @Transactional
    public GiaoDichDetailResponse updateGiaoDich(Long id, GiaoDichRequest request) {
        NguoiDungNoiBo nguoiDung = xacThucNguoiDungNoiBo();
        GiaoDich giaoDich = giaoDichRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        // getId() on the lazy reference does not load the row, so a soft-deleted staff member is fine here.
        NhanVien nhanVienCu = giaoDich.getNhanVien();
        Long nhanVienCuId = nhanVienCu == null ? null : nhanVienCu.getId();
        if (!GiaoDichQuyen.coTheSua(nguoiDung.laAdmin(), nguoiDung.nhanVienId(), nhanVienCuId,
                giaoDich.getTinhTrang())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_KHONG_CO_QUYEN_SUA);
        }
        NhanVien nhanVien = chonNhanVienGiaoDich(nguoiDung, request.nhanVienId(), nhanVienCu);

        BatDongSan batDongSanCu = giaoDich.getBatDongSan();
        BatDongSan batDongSanMoi = khoaBatDongSan(request.maBds());
        boolean cungBatDongSan = batDongSanMoi.getId().equals(batDongSanCu.getId());
        boolean daThanhCong = giaoDich.getTinhTrang() == TinhTrangGiaoDich.THANH_CONG;
        // A sold property is only allowed when it was sold by this very transaction.
        if (batDongSanMoi.getTinhTrang() == TinhTrangBds.DA_BAN && !(cungBatDongSan && daThanhCong)) {
            throw BadRequestException.fieldError("maBds", MSG_BDS_DA_BAN);
        }
        TinhTrangGiaoDich tinhTrangMoi = request.tinhTrang() == null ? giaoDich.getTinhTrang() : request.tinhTrang();

        giaoDich.setNhanVien(nhanVien);
        ganDuLieu(giaoDich, request, batDongSanMoi);
        giaoDich.setTinhTrang(tinhTrangMoi);
        boolean thanhCongMoi = tinhTrangMoi == TinhTrangGiaoDich.THANH_CONG;
        if (daThanhCong && (!cungBatDongSan || !thanhCongMoi)) {
            batDongSanCu.setTinhTrang(TinhTrangBds.CO_SAN);
            eventPublisher.publishEvent(new BdsMoiEvent(batDongSanCu.getId(), LyDoBdsMoi.CO_SAN_LAI));
        }
        if (thanhCongMoi && !(daThanhCong && cungBatDongSan)) {
            banBatDongSan(batDongSanMoi, giaoDich);
        }
        giaoDichRepository.flush();
        log.info("hanhDong=SUA doiTuong=GIAO_DICH id={} maGd={} maBds={} soTien={} tinhTrang={} nhanVienId={} "
                        + "ketQua=THANH_CONG", giaoDich.getId(), giaoDich.getMaGd(), batDongSanMoi.getMaBds(),
                giaoDich.getSoTien(), tinhTrangMoi, nguoiDung.nhanVienId());
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.SUA_GIAO_DICH, "GIAO_DICH",
                giaoDich.getId(), moTaGiaoDich(giaoDich.getMaGd(), batDongSanMoi.getMaBds(), tinhTrangMoi)));
        return getGiaoDich(id);
    }

    /** Property by code with a row lock; trims the code typed by the user. */
    private BatDongSan khoaBatDongSan(String maBds) {
        return giaoDichRepository.findBatDongSanForUpdate(maBds.trim())
                .orElseThrow(() -> BadRequestException.fieldError("maBds", MSG_BDS_KHONG_HOP_LE));
    }

    /**
     * Checks shared by create and edit, then copies the form onto the transaction. The seller must own the
     * property; the buyer must be a buying customer other than the seller (trangThaiDuyet only concerns the
     * right to post properties for sale, not buying).
     */
    private void ganDuLieu(GiaoDich giaoDich, GiaoDichRequest request, BatDongSan batDongSan) {
        KhachHang benBan = khachHangRepository.findById(request.khBanId())
                .filter(kh -> batDongSan.getKhachHang() != null
                        && kh.getId().equals(batDongSan.getKhachHang().getId()))
                .orElseThrow(() -> BadRequestException.fieldError("khBanId", MSG_BEN_BAN_KHONG_HOP_LE));
        KhachHang benMua = khachHangRepository.findById(request.khMuaId())
                .filter(KhachHang::isLaKhMua)
                .filter(kh -> !kh.getId().equals(benBan.getId()))
                .orElseThrow(() -> BadRequestException.fieldError("khMuaId", MSG_BEN_MUA_KHONG_HOP_LE));
        BigDecimal soTien = new BigDecimal(request.soTien());
        if (soTien.signum() <= 0) {
            throw BadRequestException.fieldError("soTien", MSG_SO_TIEN_DUONG);
        }
        // Checked against Vietnam's date, not the server's, so early-morning "today" is not rejected on UTC hosts.
        if (request.ngayGd().isAfter(LocalDate.now(MUI_GIO_VN))) {
            throw BadRequestException.fieldError("ngayGd", GiaoDichRequest.MSG_NGAY_GD);
        }
        giaoDich.setKhMua(benMua);
        giaoDich.setKhBan(benBan);
        giaoDich.setBatDongSan(batDongSan);
        giaoDich.setMoTa(StringUtils.hasText(request.moTa()) ? request.moTa().trim() : null);
        giaoDich.setSoTien(soTien);
        giaoDich.setNgayGd(request.ngayGd());
        giaoDich.setTyLeHoaHong(request.tyLeHoaHong());
    }

    /** E4: the property becomes Đã bán and its other transactions in progress fail. */
    private void banBatDongSan(BatDongSan batDongSan, GiaoDich giaoDichThanhCong) {
        batDongSan.setTinhTrang(TinhTrangBds.DA_BAN);
        int soGiaoDichThatBai = giaoDichRepository.markOtherInProgressAsFailed(batDongSan.getId(),
                giaoDichThanhCong.getId(), TinhTrangGiaoDich.DANG_XU_LY, TinhTrangGiaoDich.THAT_BAI);
        log.info("hanhDong=CHUYEN_THANH_CONG doiTuong=GIAO_DICH id={} maGd={} maBds={} soTien={} "
                        + "soGiaoDichKhacThatBai={} ketQua=THANH_CONG", giaoDichThanhCong.getId(),
                giaoDichThanhCong.getMaGd(), batDongSan.getMaBds(), giaoDichThanhCong.getSoTien(), soGiaoDichThatBai);
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.GIAO_DICH_THANH_CONG,
                "GIAO_DICH", giaoDichThanhCong.getId(), moTaGiaoDich(giaoDichThanhCong.getMaGd(),
                        batDongSan.getMaBds(), TinhTrangGiaoDich.THANH_CONG)));
    }

    private static String moTaGiaoDich(String maGd, String maBds, TinhTrangGiaoDich tinhTrang) {
        return "maGd=" + maGd + " maBds=" + maBds + " tinhTrang=" + tinhTrang;
    }

    /**
     * Staff member of the transaction. Left empty or set to oneself, it stays as it is (create: the signed-in
     * staff member; edit: the current one). Only Admin may pick someone else (A1).
     */
    private NhanVien chonNhanVienGiaoDich(NguoiDungNoiBo nguoiDung, Long nhanVienId, NhanVien hienTai) {
        if (nhanVienId == null) {
            return hienTai != null ? hienTai : nhanVienRepository.getReferenceById(nguoiDung.nhanVienId());
        }
        if (hienTai != null && nhanVienId.equals(hienTai.getId())) {
            return hienTai;
        }
        if (nhanVienId.equals(nguoiDung.nhanVienId()) && (hienTai == null || nguoiDung.laAdmin())) {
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
        log.info("hanhDong=XOA doiTuong=GIAO_DICH id={} maGd={} nhanVienId={} ketQua=THANH_CONG",
                giaoDich.getId(), giaoDich.getMaGd(), nguoiDung.nhanVienId());
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.XOA_GIAO_DICH, "GIAO_DICH",
                giaoDich.getId(), "maGd=" + giaoDich.getMaGd()));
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
