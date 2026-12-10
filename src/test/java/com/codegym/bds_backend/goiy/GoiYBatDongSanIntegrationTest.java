package com.codegym.bds_backend.goiy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.auth.TaiKhoanRepository;
import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.BatDongSanRepository;
import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.goiy.dto.GoiYBatDongSanResponse;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.khachhang.KhachHangRepository;
import com.codegym.bds_backend.nhanvien.NhanVien;
import com.codegym.bds_backend.nhanvien.NhanVienRepository;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.NhuCauRepository;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class GoiYBatDongSanIntegrationTest {
    private static final String TIEN_TO = "IT85";
    private static final BigDecimal DIEN_TICH = new BigDecimal("7777.70");
    private static final long GIA_MIN = 8_765_000_000L;
    private static final long GIA_MAX = 8_766_000_000L;

    @Autowired
    private GoiYBatDongSanService goiYBatDongSanService;

    @Autowired
    private NhanVienRepository nhanVienRepository;

    @Autowired
    private KhachHangRepository khachHangRepository;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private NhuCauRepository nhuCauRepository;

    @Autowired
    private BatDongSanRepository batDongSanRepository;

    private Long taiKhoanAdminId;
    private Long taiKhoanKhachAId;
    private Long khachBId;
    private Long nhuCauId;
    private Long bdsKhopId;
    private Long bdsGia0Id;
    private Long bdsCuaKhachAId;
    private Long bdsCuaKhachDaXoaId;

    @BeforeEach
    void setUp() {
        NhanVien admin = nhanVienRepository.save(nhanVienAdmin());
        taiKhoanAdminId = taiKhoanRepository.save(taiKhoan("it85_admin", admin, null)).getId();

        KhachHang khachA = khachHangRepository.save(khachHang("A", "0985850001", null));
        taiKhoanKhachAId = taiKhoanRepository.save(taiKhoan("it85_khach_a", null, khachA)).getId();
        KhachHang khachB = khachHangRepository.save(khachHang("B", "0985850002", null));
        khachBId = khachB.getId();
        KhachHang khachC = khachHangRepository.save(khachHang("C", "0985850003", LocalDateTime.now()));

        nhuCauId = nhuCauRepository.save(nhuCau("NC-A", khachA)).getId();

        bdsKhopId = batDongSanRepository.save(batDongSan("BDS-KHOP", khachB, GIA_MIN)).getId();
        bdsGia0Id = batDongSanRepository.save(batDongSan("BDS-GIA0", khachB, 0L)).getId();
        bdsCuaKhachAId = batDongSanRepository.save(batDongSan("BDS-A", khachA, GIA_MIN)).getId();
        bdsCuaKhachDaXoaId = batDongSanRepository.save(batDongSan("BDS-C", khachC, GIA_MIN)).getId();
    }

    @Test
    void shouldChiGoiYBdsKhopVoi100DiemVaLoaiBdsKhongHopLe() {
        List<GoiYBatDongSanResponse> ketQua = goiYBatDongSanService.findGoiYBatDongSan(taiKhoanAdminId, nhuCauId);

        assertEquals(List.of(bdsKhopId), ids(ketQua));
        assertEquals(100, ketQua.get(0).diemPhuHop());
        assertEquals(khachBId, ketQua.get(0).batDongSan().khachHangId());
        List<Long> idsGoiY = ids(ketQua);
        assertFalse(idsGoiY.contains(bdsGia0Id));
        assertFalse(idsGoiY.contains(bdsCuaKhachAId));
        assertFalse(idsGoiY.contains(bdsCuaKhachDaXoaId));
    }

    @Test
    void shouldTraCungDanhSachVaAnChuSoHuuWhenKhachXemNhuCauCuaMinh() {
        List<GoiYBatDongSanResponse> theoAdmin = goiYBatDongSanService.findGoiYBatDongSan(taiKhoanAdminId, nhuCauId);
        List<GoiYBatDongSanResponse> theoKhach = goiYBatDongSanService.findGoiYBatDongSan(taiKhoanKhachAId, nhuCauId);

        assertFalse(theoKhach.isEmpty());
        assertEquals(ids(theoAdmin), ids(theoKhach));
        theoKhach.forEach(item -> assertNull(item.batDongSan().khachHangId()));
    }

    @Test
    void shouldThrowNotFoundWhenKhachCuaNhuCauDaBiXoa() {
        KhachHang khachDaXoa = khachHangRepository.save(khachHang("D", "0985850004", LocalDateTime.now()));
        Long nhuCauCuaKhachDaXoaId = nhuCauRepository.save(nhuCau("NC-D", khachDaXoa)).getId();

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> goiYBatDongSanService.findGoiYBatDongSan(taiKhoanAdminId, nhuCauCuaKhachDaXoaId));

        assertEquals(GoiYBatDongSanService.MSG_KHONG_TIM_THAY_NHU_CAU, ex.getMessage());
        assertTrue(nhuCauRepository.findById(nhuCauCuaKhachDaXoaId).isPresent());
    }

    @Test
    void shouldChiGoiYCanHoWhenNhuCauLaCanHo() {
        List<GoiYBatDongSanResponse> ketQua = goiYBatDongSanService.findGoiYBatDongSan(taiKhoanAdminId, 1601L);

        assertTrue(ids(ketQua).containsAll(List.of(1601L, 1602L, 1603L, 1604L)));
        ketQua.forEach(item -> assertEquals(LoaiBds.CAN_HO, item.batDongSan().loaiBds()));
        assertEquals(1603L, ketQua.get(0).batDongSan().id());
        assertEquals(100, ketQua.get(0).diemPhuHop());
    }

    private static List<Long> ids(List<GoiYBatDongSanResponse> ketQua) {
        return ketQua.stream().map(item -> item.batDongSan().id()).toList();
    }

    private static NhanVien nhanVienAdmin() {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setMaNv(TIEN_TO + "-NV-ADMIN");
        nhanVien.setHoTen("Quản trị kiểm thử");
        nhanVien.setNgaySinh(LocalDate.of(1990, 1, 1));
        nhanVien.setGioiTinh(GioiTinh.NAM);
        nhanVien.setDiaChi("Địa chỉ kiểm thử");
        nhanVien.setSoDienThoai("0985850000");
        nhanVien.setEmail("it85.admin@kiemthu.local");
        nhanVien.setChucVu("TRUONG_PHONG");
        nhanVien.setLaAdmin(true);
        return nhanVien;
    }

    private static KhachHang khachHang(String hauTo, String soDienThoai, LocalDateTime deletedAt) {
        KhachHang khachHang = new KhachHang();
        khachHang.setMaKh(TIEN_TO + "-KH-" + hauTo);
        khachHang.setHoTen("Khách kiểm thử " + hauTo);
        khachHang.setLaKhMua(true);
        khachHang.setLaKhBan(true);
        khachHang.setSoDienThoai(soDienThoai);
        khachHang.setEmail("it85.khach." + hauTo.toLowerCase() + "@kiemthu.local");
        khachHang.setDeletedAt(deletedAt);
        return khachHang;
    }

    private static TaiKhoan taiKhoan(String tenDangNhap, NhanVien nhanVien, KhachHang khachHang) {
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setTenDangNhap(tenDangNhap);
        taiKhoan.setNhanVien(nhanVien);
        taiKhoan.setKhachHang(khachHang);
        return taiKhoan;
    }

    private static NhuCau nhuCau(String hauTo, KhachHang khachHang) {
        NhuCau nhuCau = new NhuCau();
        nhuCau.setMaNc(TIEN_TO + "-" + hauTo);
        nhuCau.setKhachHang(khachHang);
        nhuCau.setLoaiBds(LoaiBds.DAT);
        nhuCau.setViTri(ViTri.NGOAI_O);
        nhuCau.setDienTichMin(DIEN_TICH);
        nhuCau.setDienTichMax(DIEN_TICH);
        nhuCau.setGiaMin(GIA_MIN);
        nhuCau.setGiaMax(GIA_MAX);
        nhuCau.setTrangThai(TrangThaiNhuCau.DA_DUYET);
        return nhuCau;
    }

    private static BatDongSan batDongSan(String hauTo, KhachHang chuSoHuu, long gia) {
        BatDongSan bds = new BatDongSan();
        bds.setMaBds(TIEN_TO + "-" + hauTo);
        bds.setKhachHang(chuSoHuu);
        bds.setLoaiBds(LoaiBds.DAT);
        bds.setDiaChi("Địa chỉ kiểm thử " + hauTo);
        bds.setViTri(ViTri.NGOAI_O);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(DIEN_TICH);
        bds.setGia(BigDecimal.valueOf(gia));
        bds.setTinhTrang(TinhTrangBds.CO_SAN);
        bds.setNgayDang(LocalDate.now());
        return bds;
    }
}
