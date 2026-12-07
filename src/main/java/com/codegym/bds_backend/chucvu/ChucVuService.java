package com.codegym.bds_backend.chucvu;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.chucvu.dto.ChucVuRequest;
import com.codegym.bds_backend.chucvu.dto.ChucVuResponse;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChucVuService {
    private static final String TIEN_TO_MA = "CV";
    private static final Pattern MAU_MA_TU_SINH = Pattern.compile("^" + TIEN_TO_MA + "(\\d{3,})$");
    private static final String TRUONG_TEN = "ten";
    private static final String MSG_TEN_TRUNG = "Tên chức vụ đã tồn tại";
    private static final String MSG_KHONG_TIM_THAY = "Không tìm thấy chức vụ";
    private static final String MSG_CHUA_DANG_NHAP = "Vui lòng đăng nhập";
    private static final String MSG_TAI_KHOAN_NOT_FOUND = "Không tìm thấy tài khoản";
    private static final String MSG_TAI_KHOAN_BI_KHOA = "Tài khoản đã bị khóa";
    private static final String MSG_KHONG_CO_QUYEN = "Bạn không có quyền thực hiện chức năng này";

    private final ChucVuRepository chucVuRepository;
    private final NhanVienRepository nhanVienRepository;
    private final TaiKhoanRepository taiKhoanRepository;

    @Transactional(readOnly = true)
    public List<ChucVuResponse> findDanhSachChucVu(JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        return chucVuRepository.findDanhSachChucVu();
    }

    @Transactional
    public ChucVuResponse createChucVu(ChucVuRequest request, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        String ten = request.ten().trim();
        List<ChucVu> tatCaChucVu = chucVuRepository.findAllForUpdate();
        kiemTraTenChuaTonTai(tatCaChucVu, ten, null);

        ChucVu chucVu = new ChucVu();
        chucVu.setMa(sinhMaChucVu(tatCaChucVu));
        chucVu.setTen(ten);
        chucVu = chucVuRepository.saveAndFlush(chucVu);
        log.info("Tạo chức vụ thành công, id: {}, mã: {}", chucVu.getId(), chucVu.getMa());
        return new ChucVuResponse(chucVu.getId(), chucVu.getMa(), chucVu.getTen(), 0L);
    }

    @Transactional
    public ChucVuResponse updateChucVu(Long id, ChucVuRequest request, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        String ten = request.ten().trim();
        List<ChucVu> tatCaChucVu = chucVuRepository.findAllForUpdate();
        ChucVu chucVu = tatCaChucVu.stream()
                .filter(cv -> cv.getId().equals(id) && cv.getDeletedAt() == null)
                .findFirst()
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        kiemTraTenChuaTonTai(tatCaChucVu, ten, id);

        chucVu.setTen(ten);
        log.info("Cập nhật chức vụ thành công, id: {}", id);
        return new ChucVuResponse(chucVu.getId(), chucVu.getMa(), chucVu.getTen(),
                nhanVienRepository.countByChucVu(chucVu.getMa()));
    }

    @Transactional
    public void deleteChucVu(Long id, JwtPrincipal principal) {
        kiemTraAdminHopLe(principal);
        ChucVu chucVu = chucVuRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException(MSG_KHONG_TIM_THAY));
        chucVuRepository.delete(chucVu);
        log.info("Xóa mềm chức vụ thành công, id: {}", id);
    }

    private static void kiemTraTenChuaTonTai(List<ChucVu> tatCaChucVu, String ten, Long idBoQua) {
        boolean trung = tatCaChucVu.stream()
                .filter(cv -> cv.getDeletedAt() == null)
                .filter(cv -> !cv.getId().equals(idBoQua))
                .anyMatch(cv -> cv.getTen().trim().equalsIgnoreCase(ten));
        if (trung) {
            throw BusinessException.fieldConflict(TRUONG_TEN, MSG_TEN_TRUNG);
        }
    }

    private static String sinhMaChucVu(List<ChucVu> tatCaChucVu) {
        long soLonNhat = 0;
        for (ChucVu cv : tatCaChucVu) {
            Matcher matcher = MAU_MA_TU_SINH.matcher(cv.getMa());
            if (matcher.matches()) {
                soLonNhat = Math.max(soLonNhat, Long.parseLong(matcher.group(1)));
            }
        }
        return TIEN_TO_MA + String.format("%03d", soLonNhat + 1);
    }

    private void kiemTraAdminHopLe(JwtPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, MSG_CHUA_DANG_NHAP);
        }
        TaiKhoan taiKhoan = taiKhoanRepository
                .findWithChuSoHuuById(principal.userId())
                .filter(TaiKhoan::chuSoHuuConHieuLuc)
                .orElseThrow(() -> new NotFoundException(MSG_TAI_KHOAN_NOT_FOUND));
        if (taiKhoan.isBiKhoa()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_TAI_KHOAN_BI_KHOA);
        }
        if (taiKhoan.getNhanVien() == null || !taiKhoan.getNhanVien().isLaAdmin()) {
            throw new BusinessException(HttpStatus.FORBIDDEN, MSG_KHONG_CO_QUYEN);
        }
    }
}
