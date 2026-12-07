package com.codegym.bds_backend.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TaiKhoanHopLeChecker {
    private final TaiKhoanRepository taiKhoanRepository;

    public boolean isTaiKhoanHopLe(Long taiKhoanId) {
        if (taiKhoanId == null) {
            return false;
        }
        return taiKhoanRepository.findWithChuSoHuuById(taiKhoanId)
                .map(taiKhoan -> !taiKhoan.isBiKhoa() && taiKhoan.chuSoHuuConHieuLuc())
                .orElse(false);
    }
}
