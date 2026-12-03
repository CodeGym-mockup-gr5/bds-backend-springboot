package com.codegym.bds_backend.khachhang;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.khachhang.dto.KhachHangProfileResponse;
import com.codegym.bds_backend.khachhang.dto.UpdateKhachHangProfileRequest;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class KhachHangProfileService {
    private static final String MSG_DINH_DANH_DA_KHOA = "Thông tin định danh đã khóa, vui lòng liên hệ quản lý";

    private final KhachHangRepository khachHangRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final NhanVienRepository nhanVienRepository;

    @Transactional(readOnly = true)
    public KhachHangProfileResponse getProfileKhachHang(Long taiKhoanId) {
        return toResponse(findKhachHangByTaiKhoanId(taiKhoanId));
    }

    @Transactional
    public KhachHangProfileResponse updateProfileKhachHang(Long taiKhoanId, UpdateKhachHangProfileRequest request) {
        KhachHang khachHang = findKhachHangByTaiKhoanId(taiKhoanId);

        if (coTheSuaThongTinDinhDanh(khachHang)) {
            updateThongTinDinhDanh(khachHang, request);
        } else {
            checkThongTinDinhDanhKhongDoi(khachHang, request);
        }

        khachHang.setHoTen(request.hoTen().trim());
        khachHang.setNgaySinh(request.ngaySinh());
        khachHang.setGioiTinh(request.gioiTinh());
        khachHang.setDiaChi(request.diaChi());

        KhachHang saved = khachHangRepository.save(khachHang);
        log.info("Khách hàng {} cập nhật thông tin cá nhân", saved.getId());
        return toResponse(saved);
    }

    static boolean coTheSuaThongTinDinhDanh(KhachHang khachHang) {
        return !khachHang.isLaKhBan() || khachHang.getTrangThaiDuyet() == TrangThaiDuyet.TU_CHOI;
    }

    private void updateThongTinDinhDanh(KhachHang khachHang, UpdateKhachHangProfileRequest request) {
        Long id = khachHang.getId();
        String email = request.email();
        if (email == null) {
            throw BadRequestException.fieldError("email", "Khách hàng đã có tài khoản, không thể bỏ trống email");
        }
        if (!email.equalsIgnoreCase(khachHang.getEmail())
                && (khachHangRepository.existsByEmailIgnoreCaseAndIdNot(email, id)
                        || nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted(email))) {
            throw BusinessException.fieldConflict("email", "Email đã được sử dụng");
        }

        String soCccd = request.soCccd();
        if (khachHang.isLaKhBan() && soCccd == null) {
            throw BadRequestException.fieldError("soCccd", "Khách bán cần có số CCCD");
        }
        if (soCccd != null && !soCccd.equals(khachHang.getSoCccd())
                && khachHangRepository.countSoCccdIncludingDeleted(soCccd, id) > 0) {
            throw BusinessException.fieldConflict("soCccd", "Số CCCD đã tồn tại");
        }

        khachHang.setEmail(email);
        khachHang.setSoDienThoai(request.soDienThoai());
        khachHang.setSoCccd(soCccd);
    }

    private static void checkThongTinDinhDanhKhongDoi(KhachHang khachHang, UpdateKhachHangProfileRequest request) {
        if (request.soCccd() != null && !request.soCccd().equals(khachHang.getSoCccd())) {
            throw BusinessException.fieldConflict("soCccd", MSG_DINH_DANH_DA_KHOA);
        }
        if (request.email() != null && !request.email().equalsIgnoreCase(khachHang.getEmail())) {
            throw BusinessException.fieldConflict("email", MSG_DINH_DANH_DA_KHOA);
        }
        if (request.soDienThoai() != null && !Objects.equals(request.soDienThoai(), khachHang.getSoDienThoai())) {
            throw BusinessException.fieldConflict("soDienThoai", MSG_DINH_DANH_DA_KHOA);
        }
    }

    private KhachHang findKhachHangByTaiKhoanId(Long taiKhoanId) {
        TaiKhoan taiKhoan = taiKhoanRepository.findWithChuSoHuuById(taiKhoanId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));
        KhachHang khachHang = taiKhoan.getKhachHang();
        if (khachHang == null || khachHang.getDeletedAt() != null) {
            throw new NotFoundException("Không tìm thấy thông tin khách hàng cho tài khoản này");
        }
        return khachHang;
    }

    private KhachHangProfileResponse toResponse(KhachHang khachHang) {
        return new KhachHangProfileResponse(
                khachHang.getId(),
                khachHang.getMaKh(),
                khachHang.getHoTen(),
                khachHang.getNgaySinh(),
                khachHang.getGioiTinh(),
                khachHang.getDiaChi(),
                khachHang.getSoDienThoai(),
                khachHang.getEmail(),
                khachHang.getSoCccd(),
                khachHang.isLaKhMua(),
                khachHang.isLaKhBan(),
                khachHang.getTrangThaiDuyet(),
                khachHang.getLyDoTuChoi(),
                coTheSuaThongTinDinhDanh(khachHang));
    }
}
