package com.codegym.bds_backend.nhanvien;

import com.codegym.bds_backend.auth.JwtPrincipal;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.auth.TaiKhoanService;
import com.codegym.bds_backend.chucvu.ChucVu;
import com.codegym.bds_backend.chucvu.ChucVuRepository;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.MaHienThi;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.dto.CreateNhanVienRequest;
import com.codegym.bds_backend.nhanvien.dto.NhanVienResponse;
import com.codegym.bds_backend.nhanvien.dto.UpdateNhanVienRequest;
import com.codegym.bds_backend.nhatky.HanhDongNhatKy;
import com.codegym.bds_backend.nhatky.NhatKyEvent;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NhanVienService {
    private static final String TRUONG_LA_ADMIN = "laAdmin";
    private static final String TRUONG_CHUC_VU = "chucVu";
    private static final String MSG_CHUC_VU_KHONG_HOP_LE = "Chức vụ không hợp lệ";

    private final NhanVienRepository nhanVienRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final TaiKhoanService taiKhoanService;
    private final KhachHangRepository khachHangRepository;
    private final ChucVuRepository chucVuRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PageResponse<NhanVienResponse> findDanhSachNhanVien(
            String maNv, String hoTen, String chucVu, String email, Pageable pageable) {
        String cleanMaNv = (maNv != null && !maNv.isBlank()) ? maNv.trim() : null;
        String cleanHoTen = (hoTen != null && !hoTen.isBlank()) ? hoTen.trim() : null;
        String cleanEmail = (email != null && !email.isBlank()) ? email.trim() : null;
        String cleanChucVu = (chucVu != null && !chucVu.isBlank()) ? chucVu.trim() : null;

        Page<NhanVien> page = nhanVienRepository.searchNhanVien(
                cleanMaNv, cleanHoTen, cleanChucVu, cleanEmail, pageable);
        Map<String, String> tenTheoMa = findTenChucVuTheoMa(
                page.getContent().stream().map(NhanVien::getChucVu).collect(Collectors.toSet()));
        return PageResponse.of(page.map(nv -> NhanVienResponse.fromEntity(nv, tenTheoMa.get(nv.getChucVu()))));
    }

    @Transactional(readOnly = true)
    public NhanVienResponse findNhanVienById(Long id) {
        NhanVien nv = nhanVienRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân viên"));
        return toResponse(nv);
    }

    @Transactional
    public NhanVienResponse createNhanVien(CreateNhanVienRequest request) {
        if (Boolean.TRUE.equals(request.laAdmin())) {
            throw BadRequestException.fieldError(TRUONG_LA_ADMIN, "Không thể tạo tài khoản Admin qua chức năng này");
        }

        String hoTen = request.hoTen().trim();
        String email = request.email().trim().toLowerCase();
        String soDienThoai = request.soDienThoai().trim();
        String diaChi = request.diaChi().trim();
        String maChucVu = kiemTraChucVuHopLe(request.chucVu());

        if (nhanVienRepository.existsEmailIgnoreCaseIncludingDeleted(email)
                || khachHangRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Email đã được sử dụng");
        }
        if (nhanVienRepository.existsBySoDienThoai(soDienThoai)) {
            throw new BusinessException("Số điện thoại đã được sử dụng");
        }

        String tenDangNhap = (request.tenDangNhap() != null && !request.tenDangNhap().isBlank())
                ? request.tenDangNhap().trim()
                : email.substring(0, email.indexOf('@'));

        if (taiKhoanRepository.existsByTenDangNhap(tenDangNhap)) {
            throw new BusinessException("Tên đăng nhập đã tồn tại");
        }

        NhanVien nv = new NhanVien();
        nv.setHoTen(hoTen);
        nv.setNgaySinh(request.ngaySinh());
        nv.setGioiTinh(request.gioiTinh());
        nv.setDiaChi(diaChi);
        nv.setSoDienThoai(soDienThoai);
        nv.setEmail(email);
        nv.setChucVu(maChucVu);
        nv.setLaAdmin(false);

        nv = nhanVienRepository.saveAndFlush(nv);
        nv.setMaNv(MaHienThi.format(MaHienThi.NHAN_VIEN, nv.getId()));

        taiKhoanService.createTaiKhoanChoNhanVien(nv, tenDangNhap);
        log.info("Tạo mới nhân viên thành công, id: {}, mã: {}", nv.getId(), nv.getMaNv());
        return toResponse(nv);
    }

    @Transactional
    public NhanVienResponse updateNhanVien(Long id, UpdateNhanVienRequest request) {
        NhanVien nv = nhanVienRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân viên"));

        if (request.laAdmin() != null && request.laAdmin() != nv.isLaAdmin()) {
            throw BadRequestException.fieldError(TRUONG_LA_ADMIN, "Không thể thay đổi quyền Admin");
        }

        String newEmail = request.email().trim().toLowerCase();
        String newPhone = request.soDienThoai().trim();
        String maChucVu = request.chucVu().trim();
        if (!maChucVu.equals(nv.getChucVu())) {
            kiemTraChucVuHopLe(maChucVu);
        }

        if (!nv.getEmail().equalsIgnoreCase(newEmail)) {
            if (nhanVienRepository.existsByEmailIgnoreCaseAndIdNot(newEmail, id)
                    || khachHangRepository.existsByEmailIgnoreCase(newEmail)) {
                throw BusinessException.fieldConflict("email", "Email đã được sử dụng");
            }
            nv.setEmail(newEmail);
        }

        if (!nv.getSoDienThoai().equals(newPhone)) {
            if (nhanVienRepository.existsBySoDienThoaiAndIdNot(newPhone, id)) {
                throw new BusinessException("Số điện thoại đã được sử dụng");
            }
            nv.setSoDienThoai(newPhone);
        }

        nv.setHoTen(request.hoTen().trim());
        nv.setNgaySinh(request.ngaySinh());
        nv.setGioiTinh(request.gioiTinh());
        nv.setDiaChi(request.diaChi().trim());
        nv.setChucVu(maChucVu);

        nv = nhanVienRepository.save(nv);
        log.info("Cập nhật thông tin nhân viên thành công, id: {}", id);
        return toResponse(nv);
    }

    @Transactional
    public void deleteNhanVien(Long id, JwtPrincipal principal) {
        NhanVien nv = nhanVienRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân viên"));

        if (principal != null && principal.userId() != null) {
            taiKhoanRepository.findWithChuSoHuuById(principal.userId()).ifPresent(tk -> {
                if (tk.getNhanVien() != null && tk.getNhanVien().getId().equals(id)) {
                    throw new BusinessException("Admin không thể tự xóa tài khoản của chính mình");
                }
            });
        }

        nhanVienRepository.delete(nv);
        log.info("hanhDong=XOA doiTuong=NHAN_VIEN id={} maNv={} ketQua=THANH_CONG", id, nv.getMaNv());
        eventPublisher.publishEvent(NhatKyEvent.ofNguoiDungHienTai(HanhDongNhatKy.XOA_NHAN_VIEN, "NHAN_VIEN", id,
                "maNv=" + nv.getMaNv()));
    }

    private String kiemTraChucVuHopLe(String chucVu) {
        String ma = chucVu.trim();
        if (!chucVuRepository.existsByMaAndDeletedAtIsNull(ma)) {
            throw BadRequestException.fieldError(TRUONG_CHUC_VU, MSG_CHUC_VU_KHONG_HOP_LE);
        }
        return ma;
    }

    private Map<String, String> findTenChucVuTheoMa(Set<String> maChucVu) {
        if (maChucVu.isEmpty()) {
            return Map.of();
        }
        return chucVuRepository.findByMaIn(maChucVu).stream()
                .collect(Collectors.toMap(ChucVu::getMa, ChucVu::getTen));
    }

    private NhanVienResponse toResponse(NhanVien nv) {
        String tenChucVu = chucVuRepository.findByMa(nv.getChucVu()).map(ChucVu::getTen).orElse(null);
        return NhanVienResponse.fromEntity(nv, tenChucVu);
    }
}
