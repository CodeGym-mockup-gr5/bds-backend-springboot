package com.codegym.bds_backend.nhucau;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhucau.dto.NhuCauPhuHopBdsFilter;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class NhuCauPhuHopBdsSpecification {
    private static final char MYSQL_SAFE_LIKE_ESCAPE = '!';

    private NhuCauPhuHopBdsSpecification() {
    }

    public static Specification<NhuCau> filterNhuCauPhuHop(
            BatDongSan bds, NhuCauPhuHopBdsFilter filter, TrangThaiNhuCau trangThaiHieuLuc) {
        return (root, query, cb) -> {
            if (bds == null
                    || bds.getKhachHang() == null
                    || bds.getLoaiBds() == null
                    || bds.getViTri() == null
                    || bds.getDienTich() == null
                    || bds.getGia() == null) {
                return cb.disjunction();
            }

            Join<NhuCau, KhachHang> khachHangJoin = root.join("khachHang");
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("loaiBds"), bds.getLoaiBds()));
            predicates.add(cb.equal(root.get("viTri"), bds.getViTri()));
            predicates.add(cb.lessThanOrEqualTo(root.get("dienTichMin"), bds.getDienTich()));
            predicates.add(cb.greaterThanOrEqualTo(root.get("dienTichMax"), bds.getDienTich()));

            Long giaFloor = toLongFloor(bds.getGia());
            Long giaCeiling = toLongCeiling(bds.getGia());

            Predicate khongGioiHanGia = cb.and(
                    cb.isNull(root.get("giaMin")),
                    cb.isNull(root.get("giaMax")));
            if (giaFloor != null && giaCeiling != null) {
                Predicate trongKhoangGia = cb.and(
                        cb.isNotNull(root.get("giaMin")),
                        cb.isNotNull(root.get("giaMax")),
                        cb.lessThanOrEqualTo(root.get("giaMin"), giaFloor),
                        cb.greaterThanOrEqualTo(root.get("giaMax"), giaCeiling));
                predicates.add(cb.or(khongGioiHanGia, trongKhoangGia));
            } else {
                predicates.add(khongGioiHanGia);
            }

            predicates.add(cb.notEqual(khachHangJoin.get("id"), bds.getKhachHang().getId()));
            predicates.add(cb.isNull(khachHangJoin.get("deletedAt")));
            predicates.add(cb.equal(root.get("trangThai"), trangThaiHieuLuc));

            themBoLocBoSung(predicates, root, khachHangJoin, cb, filter);
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static void themBoLocBoSung(
            List<Predicate> predicates,
            jakarta.persistence.criteria.Root<NhuCau> root,
            Join<NhuCau, KhachHang> khachHangJoin,
            jakarta.persistence.criteria.CriteriaBuilder cb,
            NhuCauPhuHopBdsFilter filter) {
        if (filter == null) {
            return;
        }
        if (filter.loaiBds() != null) {
            predicates.add(cb.equal(root.get("loaiBds"), filter.loaiBds()));
        }
        if (filter.viTri() != null) {
            predicates.add(cb.equal(root.get("viTri"), filter.viTri()));
        }
        if (filter.dienTichTu() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("dienTichMax"), filter.dienTichTu()));
        }
        if (filter.dienTichDen() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("dienTichMin"), filter.dienTichDen()));
        }
        if (filter.giaTu() != null || filter.giaDen() != null) {
            predicates.add(cb.isNotNull(root.get("giaMin")));
            predicates.add(cb.isNotNull(root.get("giaMax")));
            if (filter.giaTu() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("giaMax"), filter.giaTu()));
            }
            if (filter.giaDen() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("giaMin"), filter.giaDen()));
            }
        }
        if (StringUtils.hasText(filter.tuKhoa())) {
            String pattern = "%" + escapeLike(filter.tuKhoa().toLowerCase(Locale.ROOT)) + "%";
            predicates.add(cb.or(
                    cb.like(cb.lower(cb.coalesce(root.get("maNc"), "")), pattern, MYSQL_SAFE_LIKE_ESCAPE),
                    cb.like(cb.lower(cb.coalesce(khachHangJoin.get("maKh"), "")), pattern, MYSQL_SAFE_LIKE_ESCAPE),
                    cb.like(cb.lower(khachHangJoin.get("hoTen")), pattern, MYSQL_SAFE_LIKE_ESCAPE),
                    cb.like(cb.lower(cb.coalesce(root.get("ghiChu"), "")), pattern, MYSQL_SAFE_LIKE_ESCAPE)));
        }
    }

    private static Long toLongFloor(BigDecimal gia) {
        return toBoundedLong(gia.setScale(0, RoundingMode.FLOOR));
    }

    private static Long toLongCeiling(BigDecimal gia) {
        return toBoundedLong(gia.setScale(0, RoundingMode.CEILING));
    }

    private static Long toBoundedLong(BigDecimal value) {
        if (value.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) > 0
                || value.compareTo(BigDecimal.valueOf(Long.MIN_VALUE)) < 0) {
            return null;
        }
        return value.longValueExact();
    }

    static String escapeLike(String value) {
        return value
                .replace(String.valueOf(MYSQL_SAFE_LIKE_ESCAPE), "" + MYSQL_SAFE_LIKE_ESCAPE + MYSQL_SAFE_LIKE_ESCAPE)
                .replace("%", MYSQL_SAFE_LIKE_ESCAPE + "%")
                .replace("_", MYSQL_SAFE_LIKE_ESCAPE + "_");
    }
}
