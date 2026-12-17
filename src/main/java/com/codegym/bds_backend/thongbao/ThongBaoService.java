package com.codegym.bds_backend.thongbao;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.thongbao.dto.CreateThongBaoRequest;
import com.codegym.bds_backend.thongbao.dto.DanhDauTatCaDaDocResponse;
import com.codegym.bds_backend.thongbao.dto.SoChuaDocResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoCuaToiResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoPublicResponse;
import com.codegym.bds_backend.thongbao.dto.ThongBaoResponse;
import com.codegym.bds_backend.thongbao.dto.UpdateThongBaoRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ThongBaoService {
    private static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private final ThongBaoRepository thongBaoRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final ThongBaoNguoiDungRepository thongBaoNguoiDungRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ThongBaoHtmlSanitizer thongBaoHtmlSanitizer;

    public PageResponse<ThongBaoResponse> findThongBao(Pageable pageable) {
        Page<ThongBao> page = thongBaoRepository.findAllByLoaiOrderByNgayDescIdDesc(LoaiThongBao.CHUNG, pageable);
        return PageResponse.of(page.map(ThongBaoResponse::fromEntity));
    }

    public ThongBaoResponse findThongBaoById(Long id) {
        ThongBao thongBao = thongBaoRepository.findWithNguoiTaoByIdAndLoai(id, LoaiThongBao.CHUNG)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thông báo với mã " + id));
        return ThongBaoResponse.fromEntity(thongBao);
    }

    public List<ThongBaoPublicResponse> findTopThongBaoMoiNhat(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return thongBaoRepository.findAllByLoaiOrderByNgayDescIdDesc(LoaiThongBao.CHUNG, PageRequest.of(0, safeLimit))
                .getContent()
                .stream()
                .map(ThongBaoPublicResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ThongBaoResponse createThongBao(CreateThongBaoRequest request, Long userId) {
        String noiDungDaLoc = thongBaoHtmlSanitizer.sanitizeNoiDung(request.noiDung());
        TaiKhoan taiKhoan = taiKhoanRepository.findWithChuSoHuuById(userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản người tạo"));
        NhanVien nhanVien = taiKhoan.getNhanVien();
        if (nhanVien == null) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Tài khoản hiện tại không có hồ sơ nhân viên");
        }

        ThongBao thongBao = new ThongBao();
        thongBao.setTenThongBao(request.tenThongBao().trim());
        thongBao.setNoiDung(noiDungDaLoc);
        thongBao.setNgay(request.ngay());
        thongBao.setNguoiTao(nhanVien);

        ThongBao saved = thongBaoRepository.save(thongBao);
        LocalDateTime thoiDiemTao = LocalDateTime.now(MUI_GIO_VN);
        List<Long> taiKhoanNhanIds = taoTrangThaiChoTaiKhoanHoatDong(saved, userId, thoiDiemTao);
        eventPublisher.publishEvent(new ThongBaoDaTaoEvent(
                saved.getId(), saved.getTenThongBao(), saved.getNgay(), thoiDiemTao, taiKhoanNhanIds));
        log.info("Tạo mới thông báo id={} bởi nhân viên id={}", saved.getId(), nhanVien.getId());
        return ThongBaoResponse.fromEntity(saved);
    }

    @Transactional
    public void createThongBaoCaNhan(TaiKhoan nguoiNhan, String tenThongBao, String noiDung, String duongDan) {
        ThongBao thongBao = new ThongBao();
        thongBao.setLoai(LoaiThongBao.CA_NHAN);
        thongBao.setTenThongBao(tenThongBao);
        thongBao.setNoiDung(noiDung);
        thongBao.setDuongDan(duongDan);
        thongBao.setNgay(LocalDate.now(MUI_GIO_VN));
        ThongBao saved = thongBaoRepository.save(thongBao);

        ThongBaoNguoiDung tbnd = new ThongBaoNguoiDung();
        tbnd.setThongBao(saved);
        tbnd.setTaiKhoan(nguoiNhan);
        thongBaoNguoiDungRepository.save(tbnd);
        eventPublisher.publishEvent(new ThongBaoDaTaoEvent(saved.getId(), saved.getTenThongBao(), saved.getNgay(),
                LocalDateTime.now(MUI_GIO_VN), List.of(nguoiNhan.getId())));
    }

    public PageResponse<ThongBaoCuaToiResponse> findThongBaoCuaToi(
            Long taiKhoanId, boolean chiChuaDoc, Pageable pageable) {
        Page<ThongBaoNguoiDung> page =
                thongBaoNguoiDungRepository.findByTaiKhoanId(taiKhoanId, chiChuaDoc, pageable);
        return PageResponse.of(page.map(ThongBaoCuaToiResponse::fromEntity));
    }

    public SoChuaDocResponse countChuaDoc(Long taiKhoanId) {
        return new SoChuaDocResponse(thongBaoNguoiDungRepository.countChuaDocByTaiKhoanId(taiKhoanId));
    }

    @Transactional
    public ThongBaoCuaToiResponse markDaDoc(Long thongBaoId, Long taiKhoanId) {
        ThongBaoNguoiDung tbnd = thongBaoNguoiDungRepository
                .findByThongBaoIdAndTaiKhoanId(thongBaoId, taiKhoanId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thông báo"));
        if (!tbnd.isDaXem()) {
            tbnd.setDaXem(true);
            tbnd.setXemLuc(LocalDateTime.now(MUI_GIO_VN));
            tbnd = thongBaoNguoiDungRepository.save(tbnd);
        }
        return ThongBaoCuaToiResponse.fromEntity(tbnd);
    }

    @Transactional
    public DanhDauTatCaDaDocResponse markAllDaDoc(Long taiKhoanId) {
        int soDaCapNhat = thongBaoNguoiDungRepository
                .markAllDaDocByTaiKhoanId(taiKhoanId, LocalDateTime.now(MUI_GIO_VN));
        return new DanhDauTatCaDaDocResponse(soDaCapNhat);
    }

    private List<Long> taoTrangThaiChoTaiKhoanHoatDong(
            ThongBao thongBao, Long nguoiTaoTaiKhoanId, LocalDateTime thoiDiemTao) {
        List<TaiKhoan> danhSachTaiKhoan = taiKhoanRepository.findAllDangHoatDong();
        if (danhSachTaiKhoan == null || danhSachTaiKhoan.isEmpty()) {
            return List.of();
        }
        List<ThongBaoNguoiDung> danhSachTrangThai = danhSachTaiKhoan.stream()
                .map(tk -> {
                    ThongBaoNguoiDung tbnd = new ThongBaoNguoiDung();
                    tbnd.setThongBao(thongBao);
                    tbnd.setTaiKhoan(tk);
                    boolean laNguoiTao = tk.getId() != null && tk.getId().equals(nguoiTaoTaiKhoanId);
                    tbnd.setDaXem(laNguoiTao);
                    tbnd.setXemLuc(laNguoiTao ? thoiDiemTao : null);
                    return tbnd;
                })
                .toList();
        thongBaoNguoiDungRepository.saveAll(danhSachTrangThai);
        return danhSachTaiKhoan.stream()
                .map(TaiKhoan::getId)
                .filter(id -> id != null && !id.equals(nguoiTaoTaiKhoanId))
                .toList();
    }

    @Transactional
    public ThongBaoResponse updateThongBao(Long id, UpdateThongBaoRequest request) {
        String noiDungDaLoc = thongBaoHtmlSanitizer.sanitizeNoiDung(request.noiDung());
        ThongBao thongBao = thongBaoRepository.findWithNguoiTaoByIdAndLoai(id, LoaiThongBao.CHUNG)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thông báo với mã " + id));

        thongBao.setTenThongBao(request.tenThongBao().trim());
        thongBao.setNoiDung(noiDungDaLoc);
        thongBao.setNgay(request.ngay());

        ThongBao updated = thongBaoRepository.save(thongBao);
        log.info("Cập nhật thông báo id={}", updated.getId());
        return ThongBaoResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteThongBao(Long id) {
        ThongBao thongBao = thongBaoRepository.findByIdAndLoai(id, LoaiThongBao.CHUNG)
                .orElseThrow(() -> new NotFoundException("Không tồn tại dữ liệu để xóa"));
        thongBaoRepository.delete(thongBao);
        log.info("Xóa thông báo id={}", id);
    }
}