package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.khachhang.KhachHang;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class NhuCauPhuHopBdsSpecification {
    static final BigDecimal HE_SO_DIEN_TICH_MIN = new BigDecimal("0.8");
    static final BigDecimal HE_SO_DIEN_TICH_MAX = new BigDecimal("1.2");
    private static final long HE_SO_GIA_MAX_PHAN_TRAM = 115L;
    private static final BigDecimal MOT_TRAM = BigDecimal.valueOf(100);

    private NhuCauPhuHopBdsSpecification() {
    }

    public static Specification<NhuCau> filterNhuCauPhuHopSoBo(BatDongSan bds) {
        return (root, query, cb) -> {
            if (bds == null
                    || bds.getKhachHang() == null
                    || bds.getLoaiBds() == null
                    || bds.getDienTich() == null
                    || bds.getDienTich().signum() <= 0
                    || bds.getGia() == null
                    || bds.getGia().signum() <= 0) {
                return cb.disjunction();
            }

            Join<NhuCau, KhachHang> khachHangJoin = root.join("khachHang");
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("trangThai"), TrangThaiNhuCau.DA_DUYET));
            predicates.add(cb.isNull(root.get("deletedAt")));
            predicates.add(cb.equal(root.get("loaiBds"), bds.getLoaiBds()));
            predicates.add(cb.notEqual(khachHangJoin.get("id"), bds.getKhachHang().getId()));
            predicates.add(cb.isNull(khachHangJoin.get("deletedAt")));

            predicates.add(cb.isNotNull(root.get("dienTichMin")));
            predicates.add(cb.isNotNull(root.get("dienTichMax")));
            predicates.add(cb.greaterThan(root.<BigDecimal>get("dienTichMin"), BigDecimal.ZERO));
            predicates.add(cb.greaterThan(root.<BigDecimal>get("dienTichMax"), BigDecimal.ZERO));
            predicates.add(cb.lessThanOrEqualTo(
                    cb.prod(root.<BigDecimal>get("dienTichMin"), HE_SO_DIEN_TICH_MIN),
                    bds.getDienTich()));
            predicates.add(cb.greaterThanOrEqualTo(
                    cb.prod(root.<BigDecimal>get("dienTichMax"), HE_SO_DIEN_TICH_MAX),
                    bds.getDienTich()));

            Predicate khongCoNganSach = cb.or(
                    cb.isNull(root.get("giaMin")),
                    cb.isNull(root.get("giaMax")));
            Long giaBdsNhan100 = toBoundedLongCeiling(bds.getGia().multiply(MOT_TRAM));
            if (giaBdsNhan100 != null) {
                Predicate trongDungSaiGia = cb.and(
                        cb.isNotNull(root.get("giaMin")),
                        cb.isNotNull(root.get("giaMax")),
                        cb.greaterThanOrEqualTo(
                                cb.prod(root.<Long>get("giaMax"), HE_SO_GIA_MAX_PHAN_TRAM),
                                giaBdsNhan100));
                predicates.add(cb.or(khongCoNganSach, trongDungSaiGia));
            } else {
                predicates.add(khongCoNganSach);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static Long toBoundedLongCeiling(BigDecimal value) {
        BigDecimal rounded = value.setScale(0, RoundingMode.CEILING);
        if (rounded.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) > 0
                || rounded.compareTo(BigDecimal.valueOf(Long.MIN_VALUE)) < 0) {
            return null;
        }
        return rounded.longValueExact();
    }
}
