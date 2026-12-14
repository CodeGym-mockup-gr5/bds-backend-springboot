package com.codegym.bds_backend.hoithoai;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.HinhAnhBds;
import com.codegym.bds_backend.batdongsan.HinhAnhBdsRepository;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.hoithoai.dto.GuiTinNhanRequest;
import com.codegym.bds_backend.hoithoai.dto.HoiThoaiResponse;
import com.codegym.bds_backend.hoithoai.dto.TaoHoiThoaiRequest;
import com.codegym.bds_backend.hoithoai.dto.TinNhanResponse;
import com.codegym.bds_backend.thongbao.dto.SoChuaDocResponse;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HoiThoaiService {
    private static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private final HoiThoaiRepository hoiThoaiRepository;
    private final TinNhanRepository tinNhanRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final BatDongSanRepository batDongSanRepository;
    private final HinhAnhBdsRepository hinhAnhBdsRepository;
    private final ApplicationEventPublisher eventPublisher;

    private record NguoiGoi(TaiKhoan taiKhoan, boolean noiBo) {
        Long khachHangId() {
            return taiKhoan.getKhachHang().getId();
        }
    }

    @Transactional
    public HoiThoaiResponse createHoiThoai(Long taiKhoanId, TaoHoiThoaiRequest request) {
        NguoiGoi nguoiGoi = findNguoiGoi(taiKhoanId);
        BatDongSan bds = batDongSanRepository.findById(request.batDongSanId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy bất động sản"));
        Long khachHangId = nguoiGoi.khachHangId();
        if (bds.getKhachHang().getId().equals(khachHangId)) {
            throw BadRequestException.fieldError("batDongSanId", "Đây là bất động sản của bạn");
        }
        hoiThoaiRepository.insertNeuChuaCo(khachHangId, bds.getId());
        HoiThoai hoiThoai = hoiThoaiRepository.findForUpdateByKhachHangIdAndBatDongSanId(khachHangId, bds.getId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hội thoại"));
        return toResponse(List.of(hoiThoai), false).get(0);
    }

    public PageResponse<HoiThoaiResponse> findHoiThoai(Long taiKhoanId, Pageable pageable) {
        NguoiGoi nguoiGoi = findNguoiGoi(taiKhoanId);
        Page<HoiThoai> page = hoiThoaiRepository.findHoiThoai(
                nguoiGoi.noiBo() ? null : nguoiGoi.khachHangId(), pageable);
        List<HoiThoaiResponse> content = toResponse(page.getContent(), nguoiGoi.noiBo());
        return PageResponse.of(new PageImpl<>(content, page.getPageable(), page.getTotalElements()));
    }

    public SoChuaDocResponse countChuaDoc(Long taiKhoanId) {
        NguoiGoi nguoiGoi = findNguoiGoi(taiKhoanId);
        long soChuaDoc = nguoiGoi.noiBo()
                ? hoiThoaiRepository.sumNoiBoChuaDoc()
                : hoiThoaiRepository.sumKhachChuaDoc(nguoiGoi.khachHangId());
        return new SoChuaDocResponse(soChuaDoc);
    }

    public PageResponse<TinNhanResponse> findTinNhan(Long taiKhoanId, Long hoiThoaiId, Pageable pageable) {
        NguoiGoi nguoiGoi = findNguoiGoi(taiKhoanId);
        HoiThoai hoiThoai = findHoiThoaiDuocPhep(hoiThoaiId, nguoiGoi, false);
        return PageResponse.of(tinNhanRepository.findByHoiThoaiId(hoiThoai.getId(), pageable)
                .map(tinNhan -> TinNhanResponse.fromEntity(tinNhan, taiKhoanId)));
    }

    @Transactional
    public TinNhanResponse sendTinNhan(Long taiKhoanId, Long hoiThoaiId, GuiTinNhanRequest request) {
        NguoiGoi nguoiGoi = findNguoiGoi(taiKhoanId);
        HoiThoai hoiThoai = findHoiThoaiDuocPhep(hoiThoaiId, nguoiGoi, true);

        TinNhan tinNhan = new TinNhan();
        tinNhan.setHoiThoai(hoiThoai);
        tinNhan.setNguoiGui(nguoiGoi.taiKhoan());
        tinNhan.setLaNoiBo(nguoiGoi.noiBo());
        tinNhan.setNoiDung(request.noiDung().trim());
        tinNhan.setCreatedAt(LocalDateTime.now(MUI_GIO_VN));
        TinNhan saved = tinNhanRepository.saveAndFlush(tinNhan);

        hoiThoai.setTinNhanCuoi(saved.getNoiDung());
        hoiThoai.setTinNhanCuoiLuc(saved.getCreatedAt());
        if (nguoiGoi.noiBo()) {
            hoiThoai.setKhachChuaDoc(hoiThoai.getKhachChuaDoc() + 1);
            if (hoiThoai.getNhanVien() == null) {
                hoiThoai.setNhanVien(nguoiGoi.taiKhoan().getNhanVien());
            }
        } else {
            hoiThoai.setNoiBoChuaDoc(hoiThoai.getNoiBoChuaDoc() + 1);
        }

        List<Long> taiKhoanNhanIds = new ArrayList<>(hoiThoaiRepository.findTaiKhoanIdNhanVien());
        taiKhoanRepository.findByKhachHangId(hoiThoai.getKhachHang().getId())
                .ifPresent(tk -> taiKhoanNhanIds.add(tk.getId()));
        eventPublisher.publishEvent(new TinNhanMoiEvent(TinNhanResponse.fromEntity(saved, null), taiKhoanNhanIds));
        log.info("Tài khoản id={} gửi tin nhắn id={} trong hội thoại id={}", taiKhoanId, saved.getId(), hoiThoaiId);
        return TinNhanResponse.fromEntity(saved, taiKhoanId);
    }

    @Transactional
    public void markDaDoc(Long taiKhoanId, Long hoiThoaiId) {
        NguoiGoi nguoiGoi = findNguoiGoi(taiKhoanId);
        HoiThoai hoiThoai = findHoiThoaiDuocPhep(hoiThoaiId, nguoiGoi, true);
        if (nguoiGoi.noiBo()) {
            hoiThoai.setNoiBoChuaDoc(0);
        } else {
            hoiThoai.setKhachChuaDoc(0);
        }
    }

    private NguoiGoi findNguoiGoi(Long taiKhoanId) {
        TaiKhoan taiKhoan = taiKhoanRepository.findWithChuSoHuuById(taiKhoanId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));
        return new NguoiGoi(taiKhoan, taiKhoan.getNhanVien() != null);
    }

    private HoiThoai findHoiThoaiDuocPhep(Long hoiThoaiId, NguoiGoi nguoiGoi, boolean khoaGhi) {
        return (khoaGhi
                ? hoiThoaiRepository.findByIdForUpdate(hoiThoaiId)
                : hoiThoaiRepository.findById(hoiThoaiId))
                .filter(ht -> nguoiGoi.noiBo() || ht.getKhachHang().getId().equals(nguoiGoi.khachHangId()))
                .filter(ht -> hoiThoaiRepository.existsBatDongSanChuaXoa(ht.getId()))
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hội thoại"));
    }

    private List<HoiThoaiResponse> toResponse(List<HoiThoai> danhSach, boolean noiBo) {
        Map<Long, String> anhDaiDien = findAnhDaiDien(
                danhSach.stream().map(ht -> ht.getBatDongSan().getId()).toList());
        return danhSach.stream()
                .map(ht -> HoiThoaiResponse.fromEntity(ht, anhDaiDien.get(ht.getBatDongSan().getId()), noiBo))
                .toList();
    }

    private Map<Long, String> findAnhDaiDien(Collection<Long> batDongSanIds) {
        Map<Long, String> result = new HashMap<>();
        if (batDongSanIds.isEmpty()) {
            return result;
        }
        for (HinhAnhBds hinhAnh : hinhAnhBdsRepository.findByBatDongSanIds(batDongSanIds)) {
            result.putIfAbsent(hinhAnh.getBatDongSan().getId(), hinhAnh.getDuongDan());
        }
        return result;
    }
}
