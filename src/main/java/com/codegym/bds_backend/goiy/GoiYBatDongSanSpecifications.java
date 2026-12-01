package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhucau.NhuCau;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class GoiYBatDongSanSpecifications {
    static final BigDecimal HE_SO_DIEN_TICH_MIN = new BigDecimal("0.8");
    static final BigDecimal HE_SO_DIEN_TICH_MAX = new BigDecimal("1.2");
    static final BigDecimal HE_SO_GIA_MAX = new BigDecimal("1.15");

    private GoiYBatDongSanSpecifications() {
    }

    public static Specification<BatDongSan> filterBatDongSanSoBo(NhuCau nhuCau) {
        return (root, query, cb) -> {
            Join<BatDongSan, KhachHang> chuSoHuu = root.join("khachHang");
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("tinhTrang"), TinhTrangBds.CO_SAN));
            predicates.add(cb.isNull(root.get("deletedAt")));
            predicates.add(cb.equal(root.get("loaiBds"), nhuCau.getLoaiBds()));
            predicates.add(cb.isNull(chuSoHuu.get("deletedAt")));
            predicates.add(cb.notEqual(chuSoHuu.get("id"), nhuCau.getKhachHang().getId()));
            predicates.add(cb.greaterThan(root.<BigDecimal>get("gia"), BigDecimal.ZERO));
            predicates.add(cb.between(root.<BigDecimal>get("dienTich"),
                    nhuCau.getDienTichMin().multiply(HE_SO_DIEN_TICH_MIN),
                    nhuCau.getDienTichMax().multiply(HE_SO_DIEN_TICH_MAX)));
            if (nhuCau.getGiaMin() != null && nhuCau.getGiaMax() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("gia"),
                        BigDecimal.valueOf(nhuCau.getGiaMax()).multiply(HE_SO_GIA_MAX)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
