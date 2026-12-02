package com.codegym.bds_backend.goiy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanMapper;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.HinhAnhBds;
import com.codegym.bds_backend.batdongsan.HinhAnhBdsRepository;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.goiy.dto.GoiYBatDongSanResponse;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.NhuCauRepository;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class GoiYBatDongSanServiceTest {
    private static final LocalDate NGAY_GOC = LocalDate.of(2026, 11, 1);

    @Mock
    private NhuCauRepository nhuCauRepository;

    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @Mock
    private KhachHangRepository khachHangRepository;

    @Mock
    private BatDongSanRepository batDongSanRepository;

    @Mock
    private HinhAnhBdsRepository hinhAnhBdsRepository;

    @Spy
    private BatDongSanMapper batDongSanMapper = new BatDongSanMapper();

    @InjectMocks
    private GoiYBatDongSanService goiYBatDongSanService;

    private KhachHang khachCuaNhuCau;
    private KhachHang chuBdsKhac;
    private NhuCau nhuCau;

    @BeforeEach
    void setUp() {
        khachCuaNhuCau = khachHang(203L);
        chuBdsKhac = khachHang(202L);

        nhuCau = new NhuCau();
        nhuCau.setId(1503L);
        nhuCau.setMaNc("NC1503");
        nhuCau.setKhachHang(khachCuaNhuCau);
        nhuCau.setLoaiBds(LoaiBds.NHA_O);
        nhuCau.setViTri(ViTri.NGOAI_O);
        nhuCau.setDienTichMin(new BigDecimal("80"));
        nhuCau.setDienTichMax(new BigDecimal("100"));
        nhuCau.setGiaMin(3_000_000_000L);
        nhuCau.setGiaMax(4_000_000_000L);
        nhuCau.setTrangThai(TrangThaiNhuCau.DA_DUYET);
    }

    private static KhachHang khachHang(Long id) {
        KhachHang khachHang = new KhachHang();
        khachHang.setId(id);
        khachHang.setMaKh("KH" + id);
        khachHang.setHoTen("Khách " + id);
        return khachHang;
    }

    private TaiKhoan taiKhoanKhach(KhachHang khachHang) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(2L);
        taiKhoan.setKhachHang(khachHang);
        return taiKhoan;
    }

    private TaiKhoan taiKhoanNhanVien() {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setId(1L);
        taiKhoan.setNhanVien(new NhanVien());
        return taiKhoan;
    }

    private BatDongSan bds(Long id, String gia, LocalDate ngayDang) {
        BatDongSan bds = new BatDongSan();
        bds.setId(id);
        bds.setMaBds("BDS" + id);
        bds.setKhachHang(chuBdsKhac);
        bds.setLoaiBds(LoaiBds.NHA_O);
        bds.setViTri(ViTri.NGOAI_O);
        bds.setDienTich(new BigDecimal("90"));
        bds.setGia(new BigDecimal(gia));
        bds.setNgayDang(ngayDang);
        return bds;
    }

    private void giaLapTaiKhoan(TaiKhoan taiKhoan) {
        when(taiKhoanRepository.findWithChuSoHuuById(taiKhoan.getId())).thenReturn(Optional.of(taiKhoan));
    }

    private void giaLapNhuCau(boolean khachConTonTai) {
        when(nhuCauRepository.findById(1503L)).thenReturn(Optional.of(nhuCau));
        when(khachHangRepository.existsById(khachCuaNhuCau.getId())).thenReturn(khachConTonTai);
    }

    private void giaLapUngVien(List<BatDongSan> ungVien) {
        when(batDongSanRepository.findAll(ArgumentMatchers.<Specification<BatDongSan>>any())).thenReturn(ungVien);
    }

    @Test
    void shouldThrowNotFoundWhenNhuCauKhongTonTai() {
        giaLapTaiKhoan(taiKhoanNhanVien());
        when(nhuCauRepository.findById(999L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> goiYBatDongSanService.findGoiYBatDongSan(1L, 999L));

        assertEquals("Không tìm thấy nhu cầu", ex.getMessage());
        verifyNoInteractions(batDongSanRepository);
    }

    @Test
    void shouldThrowNotFoundWhenKhachCuaNhuCauDaBiXoa() {
        giaLapTaiKhoan(taiKhoanKhach(chuBdsKhac));
        giaLapNhuCau(false);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> goiYBatDongSanService.findGoiYBatDongSan(2L, 1503L));

        assertEquals("Không tìm thấy nhu cầu", ex.getMessage());
        verifyNoInteractions(batDongSanRepository);
    }

    @Test
    void shouldThrowForbiddenWhenKhachXemNhuCauCuaNguoiKhac() {
        giaLapTaiKhoan(taiKhoanKhach(chuBdsKhac));
        giaLapNhuCau(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> goiYBatDongSanService.findGoiYBatDongSan(2L, 1503L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verifyNoInteractions(batDongSanRepository);
    }

    @Test
    void shouldThrowConflictWhenNhuCauChuaDuyet() {
        nhuCau.setTrangThai(TrangThaiNhuCau.CHO_DUYET);
        giaLapTaiKhoan(taiKhoanKhach(khachCuaNhuCau));
        giaLapNhuCau(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> goiYBatDongSanService.findGoiYBatDongSan(2L, 1503L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("Nhu cầu chưa được duyệt", ex.getMessage());
        verifyNoInteractions(batDongSanRepository);
    }

    @Test
    void shouldThrowNotFoundWhenTaiKhoanHetHieuLuc() {
        when(taiKhoanRepository.findWithChuSoHuuById(5L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> goiYBatDongSanService.findGoiYBatDongSan(5L, 1503L));
        verifyNoInteractions(nhuCauRepository);
    }

    @Test
    void shouldSapXepTheoDiemRoiNgayDangRoiIdVaGioiHan10() {
        giaLapTaiKhoan(taiKhoanNhanVien());
        giaLapNhuCau(true);
        List<BatDongSan> ungVien = new ArrayList<>();
        for (long id = 1; id <= 9; id++) {
            ungVien.add(bds(id, "3500000000", NGAY_GOC.plusDays(id % 3)));
        }
        ungVien.add(bds(20L, "4300000000", NGAY_GOC.plusDays(30)));
        ungVien.add(bds(21L, "2850000000", NGAY_GOC));
        ungVien.add(bds(22L, "5000000000", NGAY_GOC.plusDays(40)));
        giaLapUngVien(ungVien);

        List<GoiYBatDongSanResponse> ketQua = goiYBatDongSanService.findGoiYBatDongSan(1L, 1503L);

        assertEquals(10, ketQua.size());
        assertEquals(List.of(8L, 5L, 2L, 7L, 4L, 1L, 9L, 6L, 3L, 21L),
                ketQua.stream().map(item -> item.batDongSan().id()).toList());
        assertEquals(100, ketQua.get(0).diemPhuHop());
        assertEquals(3, ketQua.get(0).lyDo().size());
        assertEquals(99, ketQua.get(9).diemPhuHop());
        assertNotNull(ketQua.get(0).batDongSan().tenChuSoHuu());
        assertNotNull(ketQua.get(0).batDongSan().maKh());
    }

    @Test
    void shouldGanAnhDaiDienVaAnChuSoHuuWhenKhachXem() {
        giaLapTaiKhoan(taiKhoanKhach(khachCuaNhuCau));
        giaLapNhuCau(true);
        BatDongSan bds = bds(30L, "3500000000", NGAY_GOC);
        giaLapUngVien(List.of(bds));
        HinhAnhBds anh = new HinhAnhBds();
        anh.setBatDongSan(bds);
        anh.setDuongDan("https://anh/30-1.jpg");
        when(hinhAnhBdsRepository.findByBatDongSanIds(anyCollection())).thenReturn(List.of(anh));

        List<GoiYBatDongSanResponse> ketQua = goiYBatDongSanService.findGoiYBatDongSan(2L, 1503L);

        assertEquals(1, ketQua.size());
        assertEquals("https://anh/30-1.jpg", ketQua.get(0).batDongSan().anhDaiDien());
        assertNull(ketQua.get(0).batDongSan().khachHangId());
        assertNull(ketQua.get(0).batDongSan().tenChuSoHuu());
        assertNull(ketQua.get(0).batDongSan().maKh());
        verify(hinhAnhBdsRepository).findByBatDongSanIds(List.of(30L));
    }
}
