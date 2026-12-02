package com.codegym.bds_backend.batdongsan;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class BatDongSanKhachHangSpecification {
    private static final char MYSQL_SAFE_LIKE_ESCAPE = '!';

    private BatDongSanKhachHangSpecification() {
    }

    public static Specification<BatDongSan> filterBatDongSan(
            Long khachHangId, TinhTrangBds tinhTrang, String tuKhoa) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("khachHang").get("id"), khachHangId));
            if (tinhTrang != null) {
                predicates.add(cb.equal(root.get("tinhTrang"), tinhTrang));
            }
            if (StringUtils.hasText(tuKhoa)) {
                String pattern = "%" + escapeLike(tuKhoa.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("maBds")), pattern, MYSQL_SAFE_LIKE_ESCAPE),
                        cb.like(cb.lower(root.get("diaChi")), pattern, MYSQL_SAFE_LIKE_ESCAPE)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    static String escapeLike(String value) {
        return value
                .replace(String.valueOf(MYSQL_SAFE_LIKE_ESCAPE), "" + MYSQL_SAFE_LIKE_ESCAPE + MYSQL_SAFE_LIKE_ESCAPE)
                .replace("%", MYSQL_SAFE_LIKE_ESCAPE + "%")
                .replace("_", MYSQL_SAFE_LIKE_ESCAPE + "_");
    }
}
