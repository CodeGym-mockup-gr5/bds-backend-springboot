package com.codegym.bds_backend.giaodich;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class GiaoDichSpecifications {

    private static final char MYSQL_SAFE_LIKE_ESCAPE = '!';

    private GiaoDichSpecifications() {
    }

    public static Specification<GiaoDich> timTheoTuKhoa(String tuKhoa) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(tuKhoa)) {
                return cb.conjunction();
            }
            String mau = "%" + escapeLike(tuKhoa.trim().toLowerCase(Locale.ROOT)) + "%";
            return cb.or(
                    like(cb, root.get("maGd"), mau),
                    like(cb, root.get("nhanVien").get("maNv"), mau),
                    like(cb, root.get("khMua").get("maKh"), mau),
                    like(cb, root.get("khMua").get("hoTen"), mau),
                    like(cb, root.get("khBan").get("maKh"), mau),
                    like(cb, root.get("khBan").get("hoTen"), mau),
                    like(cb, root.get("batDongSan").get("maBds"), mau));
        };
    }

    private static Predicate like(CriteriaBuilder cb, Expression<String> thuocTinh, String mau) {
        return cb.like(cb.lower(thuocTinh), mau, MYSQL_SAFE_LIKE_ESCAPE);
    }

    static String escapeLike(String giaTri) {
        return giaTri
                .replace(String.valueOf(MYSQL_SAFE_LIKE_ESCAPE), "" + MYSQL_SAFE_LIKE_ESCAPE + MYSQL_SAFE_LIKE_ESCAPE)
                .replace("%", MYSQL_SAFE_LIKE_ESCAPE + "%")
                .replace("_", MYSQL_SAFE_LIKE_ESCAPE + "_");
    }
}
