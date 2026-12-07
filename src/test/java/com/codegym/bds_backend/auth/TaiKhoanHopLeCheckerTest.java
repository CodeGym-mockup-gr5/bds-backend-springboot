package com.codegym.bds_backend.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.khachhang.KhachHang;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaiKhoanHopLeCheckerTest {
    @Mock
    private TaiKhoanRepository taiKhoanRepository;

    @InjectMocks
    private TaiKhoanHopLeChecker checker;

    @Test
    void isTaiKhoanHopLe_khachHangBinhThuong_traVeTrue() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanKhachHang(false, null)));

        assertTrue(checker.isTaiKhoanHopLe(1L));
    }

    @Test
    void isTaiKhoanHopLe_biKhoa_traVeFalse() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.of(taiKhoanKhachHang(true, null)));

        assertFalse(checker.isTaiKhoanHopLe(1L));
    }

    @Test
    void isTaiKhoanHopLe_chuSoHuuDaXoa_traVeFalse() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L))
                .thenReturn(Optional.of(taiKhoanKhachHang(false, LocalDateTime.now())));

        assertFalse(checker.isTaiKhoanHopLe(1L));
    }

    @Test
    void isTaiKhoanHopLe_khongTimThay_traVeFalse() {
        when(taiKhoanRepository.findWithChuSoHuuById(1L)).thenReturn(Optional.empty());

        assertFalse(checker.isTaiKhoanHopLe(1L));
    }

    @Test
    void isTaiKhoanHopLe_idNull_traVeFalseKhongTraDb() {
        assertFalse(checker.isTaiKhoanHopLe(null));
        verifyNoInteractions(taiKhoanRepository);
    }

    private static TaiKhoan taiKhoanKhachHang(boolean biKhoa, LocalDateTime deletedAt) {
        KhachHang khachHang = new KhachHang();
        khachHang.setDeletedAt(deletedAt);
        TaiKhoan taiKhoan = new TaiKhoan();
        taiKhoan.setKhachHang(khachHang);
        taiKhoan.setBiKhoa(biKhoa);
        return taiKhoan;
    }
}
