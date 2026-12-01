package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.nhucau.dto.NhuCauFilter;
import com.codegym.bds_backend.nhucau.dto.NhuCauKhachHangFilter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class NhuCauSpecification {
    private static final char KY_TU_THOAT = '\\';

    private NhuCauSpecification() {
    }

    public static Specification<NhuCau> timNhuCauCuaKhachHang(
            Long khachHangId, NhuCauKhachHangFilter filter, TrangThaiNhuCau trangThai) {
        List<Specification<NhuCau>> dieuKien = new ArrayList<>();
        dieuKien.add((root, query, cb) -> cb.equal(root.get("khachHang").get("id"), khachHangId));
        themDieuKienTrangThai(dieuKien, trangThai);
        themDieuKienChung(dieuKien, filter.loaiBds(), filter.viTri(), filter.dienTich());
        return Specification.allOf(dieuKien);
    }

    public static Specification<NhuCau> timNhuCau(NhuCauFilter filter) {
        List<Specification<NhuCau>> dieuKien = new ArrayList<>();
        themDieuKienTrangThai(dieuKien, filter.trangThai());
        themDieuKienChung(dieuKien, filter.loaiBds(), filter.viTri(), filter.dienTich());
        if (filter.q() != null) {
            String mau = "%" + escapeLike(filter.q().toUpperCase(Locale.ROOT)) + "%";
            dieuKien.add((root, query, cb) -> cb.or(
                    cb.like(cb.upper(root.get("maNc")), mau, KY_TU_THOAT),
                    cb.like(cb.upper(root.get("khachHang").get("maKh")), mau, KY_TU_THOAT)));
        }
        return Specification.allOf(dieuKien);
    }

    static String escapeLike(String giaTri) {
        return giaTri
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private static void themDieuKienTrangThai(List<Specification<NhuCau>> dieuKien, TrangThaiNhuCau trangThai) {
        if (trangThai != null) {
            dieuKien.add((root, query, cb) -> cb.equal(root.get("trangThai"), trangThai));
        }
    }

    private static void themDieuKienChung(
            List<Specification<NhuCau>> dieuKien, LoaiBds loaiBds, ViTri viTri, BigDecimal dienTich) {
        if (loaiBds != null) {
            dieuKien.add((root, query, cb) -> cb.equal(root.get("loaiBds"), loaiBds));
        }
        if (viTri != null) {
            dieuKien.add((root, query, cb) -> cb.equal(root.get("viTri"), viTri));
        }
        if (dienTich != null) {
            dieuKien.add((root, query, cb) -> cb.and(
                    cb.lessThanOrEqualTo(root.get("dienTichMin"), dienTich),
                    cb.greaterThanOrEqualTo(root.get("dienTichMax"), dienTich)));
        }
    }
}
