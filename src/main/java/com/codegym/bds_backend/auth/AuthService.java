package com.codegym.bds_backend.auth;

import com.codegym.bds_backend.auth.dto.ChangePasswordRequest;
import com.codegym.bds_backend.auth.dto.ForgotPasswordRequest;
import com.codegym.bds_backend.auth.dto.LoginRequest;
import com.codegym.bds_backend.auth.dto.LoginResponse;
import com.codegym.bds_backend.auth.dto.RegisterRequest;
import com.codegym.bds_backend.auth.dto.SetPasswordRequest;
import com.codegym.bds_backend.auth.dto.ThongTinTaiKhoan;
import com.codegym.bds_backend.auth.validation.PasswordPolicy;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.enums.VaiTro;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.config.AppProperties;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.khachhang.YeuCauDangTinService;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private static final String MSG_INVALID_LOGIN = "Tên đăng nhập hoặc mật khẩu không đúng";
    private static final String MSG_LOCKED =
            "Tài khoản đã bị khóa do nhập sai quá số lần cho phép. Vui lòng dùng chức năng quên mật khẩu";
    private static final String MSG_CHUA_DAT_MAT_KHAU =
            "Tài khoản chưa đặt mật khẩu. Vui lòng kiểm tra email lời mời hoặc dùng chức năng quên mật khẩu";
    private static final String MSG_CONTACT = "vui lòng liên hệ trung tâm để được hỗ trợ";

    private final TaiKhoanRepository taiKhoanRepository;
    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final TokenXacThucService tokenXacThucService;
    private final TokenBlacklistService tokenBlacklistService;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties props;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse loginTaiKhoan(LoginRequest request) {
        String tenDangNhap = request.tenDangNhap().trim();
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuByTenDangNhap(tenDangNhap)
                .orElseThrow(() -> loginThatBai(tenDangNhap, null, "KHONG_TON_TAI", invalidLogin()));
        if (!taiKhoan.chuSoHuuConHieuLuc()) {
            throw loginThatBai(tenDangNhap, taiKhoan.getId(), "HET_HIEU_LUC", invalidLogin());
        }
        if (taiKhoan.isBiKhoa()) {
            throw loginThatBai(tenDangNhap, taiKhoan.getId(), "DANG_BI_KHOA",
                    new BusinessException(HttpStatus.FORBIDDEN, MSG_LOCKED));
        }
        if (taiKhoan.getMatKhauHash() == null) {
            throw loginThatBai(tenDangNhap, taiKhoan.getId(), "CHUA_DAT_MAT_KHAU",
                    new BusinessException(HttpStatus.FORBIDDEN, MSG_CHUA_DAT_MAT_KHAU));
        }
        if (!passwordEncoder.matches(request.matKhau(), taiKhoan.getMatKhauHash())) {
            if (recordFailedLogin(taiKhoan)) {
                throw loginThatBai(tenDangNhap, taiKhoan.getId(), "SAI_MAT_KHAU_BI_KHOA",
                        new BusinessException(HttpStatus.FORBIDDEN, MSG_LOCKED));
            }
            throw loginThatBai(tenDangNhap, taiKhoan.getId(), "SAI_MAT_KHAU", invalidLogin());
        }
        taiKhoan.setSoLanDangNhapSai(0);
        log.info("hanhDong=DANG_NHAP doiTuong=TAI_KHOAN id={} tenDangNhap={} ketQua=THANH_CONG",
                taiKhoan.getId(), tenDangNhap);
        ThongTinTaiKhoan thongTin = toThongTin(taiKhoan);
        eventPublisher.publishEvent(NhatKyEvent.of(HanhDongNhatKy.DANG_NHAP_THANH_CONG, taiKhoan.getId(),
                taiKhoan.getTenDangNhap(), NhatKyEvent.findVaiTroChinh(thongTin.vaiTro()),
                "TAI_KHOAN", taiKhoan.getId(), null));
        String token = jwtService.generateToken(
                new JwtPrincipal(taiKhoan.getId(), taiKhoan.getTenDangNhap(), thongTin.vaiTro()));
        return new LoginResponse(token, thongTin);
    }

    public void logoutTaiKhoan(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7).trim();
            jwtService.extractExpiration(token).ifPresent(expiresAt ->
                    tokenBlacklistService.revokeToken(token, expiresAt));
        }
        SecurityContextHolder.clearContext();
        log.info("Người dùng đã đăng xuất thành công");
    }

    @Transactional
    public ThongTinTaiKhoan registerKhachHang(RegisterRequest request) {
        String tenDangNhap = request.tenDangNhap().trim();
        String email = request.email().trim().toLowerCase();
        PasswordPolicy.validateContextMatKhau("matKhau", request.matKhau(), tenDangNhap, email);
        String soCccd = request.soCccd() == null || request.soCccd().isBlank() ? null : request.soCccd().trim();
        boolean muonDangTinBan = Boolean.TRUE.equals(request.muonDangTinBan());
        if (muonDangTinBan && soCccd == null) {
            throw BadRequestException.fieldError("soCccd", YeuCauDangTinService.MSG_CAN_CCCD);
        }
        if (taiKhoanRepository.existsByTenDangNhap(tenDangNhap)) {
            throw new BusinessException("Tên đăng nhập đã tồn tại");
        }
        if (soCccd != null && khachHangRepository.existsBySoCccd(soCccd)) {
            throw new BusinessException("Số CCCD đã tồn tại, " + MSG_CONTACT);
        }
        if (khachHangRepository.existsByEmailIgnoreCase(email) || nhanVienRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Email đã được sử dụng, " + MSG_CONTACT);
        }
        KhachHang khachHang = new KhachHang();
        khachHang.setHoTen(request.hoTen().trim());
        khachHang.setSoDienThoai(request.soDienThoai());
        khachHang.setEmail(email);
        khachHang.setSoCccd(soCccd);
        khachHang.setLaKhMua(true);
        khachHang.setLaKhBan(muonDangTinBan);
        khachHang.setTrangThaiDuyet(muonDangTinBan ? TrangThaiDuyet.CHO_DUYET : TrangThaiDuyet.DA_DUYET);
        khachHang = khachHangRepository.saveAndFlush(khachHang);
        khachHang.setMaKh(MaHienThi.format(MaHienThi.KHACH_HANG, khachHang.getId()));
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap(tenDangNhap);
        taiKhoan.setMatKhauHash(passwordEncoder.encode(request.matKhau()));
        taiKhoan.setKhachHang(khachHang);
        taiKhoan = taiKhoanRepository.save(taiKhoan);
        log.info("Đăng ký tài khoản khách hàng mới, id tài khoản {}", taiKhoan.getId());
        return toThongTin(taiKhoan);
    }

    @Transactional
    public void forgotMatKhau(ForgotPasswordRequest request) {
        taiKhoanRepository.findWithChuSoHuuByTenDangNhap(request.tenDangNhap().trim()).ifPresent(taiKhoan -> {
            String email = taiKhoan.emailLienHe();
            if (!taiKhoan.chuSoHuuConHieuLuc() || email == null || email.isBlank()) {
                log.warn("hanhDong=QUEN_MAT_KHAU doiTuong=TAI_KHOAN id={} ketQua=THAT_BAI lyDo=KHONG_CO_EMAIL_HOP_LE",
                        taiKhoan.getId());
                publishNhatKyTaiKhoan(HanhDongNhatKy.QUEN_MAT_KHAU, taiKhoan,
                        "ketQua=THAT_BAI lyDo=KHONG_CO_EMAIL_HOP_LE");
                return;
            }
            String token = tokenXacThucService.createToken(taiKhoan, LoaiToken.DAT_LAI_MAT_KHAU);
            mailService.sendDatLaiMatKhau(
                    email, taiKhoan.hoTenChuSoHuu(), token, props.security().resetPasswordTokenMinutes());
            log.info("hanhDong=QUEN_MAT_KHAU doiTuong=TAI_KHOAN id={} ketQua=DA_GUI_EMAIL", taiKhoan.getId());
            publishNhatKyTaiKhoan(HanhDongNhatKy.QUEN_MAT_KHAU, taiKhoan, "ketQua=DA_GUI_EMAIL");
        });
    }

    @Transactional
    public void setMatKhau(SetPasswordRequest request) {
        TaiKhoan taiKhoan = tokenXacThucService.consumeToken(request.token());
        if (taiKhoan.getMatKhauHash() != null
                && passwordEncoder.matches(request.matKhau(), taiKhoan.getMatKhauHash())) {
            throw BusinessException.fieldConflict(
                    "matKhau", "Mật khẩu mới không được trùng với mật khẩu cũ");
        }
        PasswordPolicy.validateContextMatKhau(
                "matKhau", request.matKhau(), taiKhoan.getTenDangNhap(), taiKhoan.emailLienHe());
        taiKhoan.setMatKhauHash(passwordEncoder.encode(request.matKhau()));
        taiKhoan.setSoLanDangNhapSai(0);
        taiKhoan.setBiKhoa(false);
        log.info("hanhDong=DAT_LAI_MAT_KHAU doiTuong=TAI_KHOAN id={} ketQua=THANH_CONG", taiKhoan.getId());
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public void changePasswordTaiKhoan(Long taiKhoanId, ChangePasswordRequest request) {
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuById(taiKhoanId)
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));

        if (!request.matKhauMoi().equals(request.xacNhanMatKhau())) {
            throw BadRequestException.fieldError("xacNhanMatKhau", "Xác nhận mật khẩu không khớp");
        }
        if (taiKhoan.getMatKhauHash() == null
                || !passwordEncoder.matches(request.matKhauCu(), taiKhoan.getMatKhauHash())) {
            log.warn("hanhDong=DOI_MAT_KHAU doiTuong=TAI_KHOAN id={} ketQua=THAT_BAI lyDo=SAI_MAT_KHAU_CU",
                    taiKhoan.getId());
            publishNhatKyTaiKhoan(HanhDongNhatKy.DOI_MAT_KHAU, taiKhoan, "ketQua=THAT_BAI lyDo=SAI_MAT_KHAU_CU");
            throw BusinessException.fieldConflict("matKhauCu", "Mật khẩu cũ không đúng");
        }
        if (passwordEncoder.matches(request.matKhauMoi(), taiKhoan.getMatKhauHash())) {
            throw BusinessException.fieldConflict(
                    "matKhauMoi", "Mật khẩu mới không được trùng với mật khẩu cũ");
        }
        PasswordPolicy.validateContextMatKhau(
                "matKhauMoi", request.matKhauMoi(), taiKhoan.getTenDangNhap(), taiKhoan.emailLienHe());

        taiKhoan.setMatKhauHash(passwordEncoder.encode(request.matKhauMoi()));
        taiKhoan.setSoLanDangNhapSai(0);
        taiKhoan.setBiKhoa(false);
        taiKhoanRepository.save(taiKhoan);
        log.info("hanhDong=DOI_MAT_KHAU doiTuong=TAI_KHOAN id={} ketQua=THANH_CONG", taiKhoan.getId());
        publishNhatKyTaiKhoan(HanhDongNhatKy.DOI_MAT_KHAU, taiKhoan, "ketQua=THANH_CONG");
    }

    @Transactional(readOnly = true)
    public ThongTinTaiKhoan findThongTinTaiKhoan(Long taiKhoanId) {
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuById(taiKhoanId)
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));
        return toThongTin(taiKhoan);
    }

    private boolean recordFailedLogin(TaiKhoan taiKhoan) {
        int soLan = taiKhoan.getSoLanDangNhapSai() + 1;
        taiKhoan.setSoLanDangNhapSai(soLan);
        if (soLan >= props.security().maxFailedLogins()) {
            taiKhoan.setBiKhoa(true);
            log.warn("hanhDong=KHOA_TAI_KHOAN doiTuong=TAI_KHOAN id={} ketQua=THANH_CONG soLanSai={}",
                    taiKhoan.getId(), soLan);
            return true;
        }
        return false;
    }

    private static ThongTinTaiKhoan toThongTin(TaiKhoan taiKhoan) {
        List<String> vaiTro = new ArrayList<>();
        if (taiKhoan.getNhanVien() != null) {
            vaiTro.add(VaiTro.NHAN_VIEN.authority());
            if (taiKhoan.getNhanVien().isLaAdmin()) {
                vaiTro.add(VaiTro.ADMIN.authority());
            }
        }
        KhachHang khachHang = taiKhoan.getKhachHang();
        Boolean laKhBan = null;
        String trangThaiDuyet = null;
        if (khachHang != null) {
            vaiTro.add(VaiTro.KHACH_HANG.authority());
            laKhBan = khachHang.isLaKhBan();
            trangThaiDuyet = khachHang.getTrangThaiDuyet() != null ? khachHang.getTrangThaiDuyet().name() : null;
        }
        return new ThongTinTaiKhoan(taiKhoan.getId(), taiKhoan.getTenDangNhap(), taiKhoan.hoTenChuSoHuu(),
                List.copyOf(vaiTro), laKhBan, trangThaiDuyet);
    }

    private BusinessException loginThatBai(
            String tenDangNhap, Long taiKhoanId, String lyDo, BusinessException loi) {
        log.warn("hanhDong=DANG_NHAP doiTuong=TAI_KHOAN id={} tenDangNhap={} ketQua=THAT_BAI lyDo={}",
                taiKhoanId, tenDangNhap, lyDo);
        eventPublisher.publishEvent(NhatKyEvent.of(HanhDongNhatKy.DANG_NHAP_THAT_BAI, null, tenDangNhap, null,
                "TAI_KHOAN", null, "lyDo=" + lyDo));
        return loi;
    }

    private void publishNhatKyTaiKhoan(HanhDongNhatKy hanhDong, TaiKhoan taiKhoan, String moTa) {
        eventPublisher.publishEvent(NhatKyEvent.of(hanhDong, taiKhoan.getId(), taiKhoan.getTenDangNhap(),
                NhatKyEvent.findVaiTroChinh(toThongTin(taiKhoan).vaiTro()), "TAI_KHOAN", taiKhoan.getId(), moTa));
    }

    private static BusinessException invalidLogin() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, MSG_INVALID_LOGIN);
    }
}
