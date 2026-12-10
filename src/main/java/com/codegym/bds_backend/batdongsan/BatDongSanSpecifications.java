package com.codegym.bds_backend.batdongsan;

import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLySearchRequest;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanSearchRequest;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.util.LikeEscaper;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class BatDongSanSpecifications {

    private BatDongSanSpecifications() {
    }

    public static Specification<BatDongSan> filterBatDongSan(
            BatDongSanSearchRequest request, TinhTrangBds tinhTrang, Long khachHangId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            addThuocTinhBdsFilters(predicates, cb, root, new ThuocTinhBdsFilter(
                    request.loaiBds(), request.viTri(), request.huong(),
                    request.dienTichTu(), request.dienTichDen(), request.giaTu(), request.giaDen()));
            addEqual(predicates, cb, root, "tinhTrang", tinhTrang);
            if (khachHangId != null) {
                predicates.add(cb.equal(root.get("khachHang").get("id"), khachHangId));
            }
            if (StringUtils.hasText(request.tuKhoa())) {
                String pattern = LikeEscaper.containsPattern(request.tuKhoa());
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("maBds")), pattern, LikeEscaper.ESCAPE_CHAR),
                        cb.like(cb.lower(root.<String>get("diaChi")), pattern, LikeEscaper.ESCAPE_CHAR)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<BatDongSan> filterBatDongSanCoSanTheoDuAn(Long duAnId) {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("duAn").get("id"), duAnId),
                cb.equal(root.get("tinhTrang"), TinhTrangBds.CO_SAN),
                cb.isNull(root.get("khachHang").get("deletedAt")));
    }

    public static Specification<BatDongSan> filterBatDongSanQuanLy(BatDongSanQuanLySearchRequest request) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            addThuocTinhBdsFilters(predicates, cb, root, new ThuocTinhBdsFilter(
                    request.loaiBds(), request.viTri(), request.huong(),
                    request.dienTichTu(), request.dienTichDen(), request.giaTu(), request.giaDen()));
            if (StringUtils.hasText(request.maBds())) {
                String pattern = LikeEscaper.containsPattern(request.maBds());
                predicates.add(cb.like(cb.lower(root.<String>get("maBds")), pattern, LikeEscaper.ESCAPE_CHAR));
            }
            if (StringUtils.hasText(request.maKh())) {
                String pattern = LikeEscaper.containsPattern(request.maKh());
                predicates.add(cb.like(
                        cb.lower(root.get("khachHang").<String>get("maKh")), pattern, LikeEscaper.ESCAPE_CHAR));
            }
            if (request.tinhTrang() != null && !request.tinhTrang().isEmpty()) {
                predicates.add(root.get("tinhTrang").in(request.tinhTrang()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static void addThuocTinhBdsFilters(List<Predicate> predicates, CriteriaBuilder cb,
            Root<BatDongSan> root, ThuocTinhBdsFilter filter) {
        addEqual(predicates, cb, root, "loaiBds", filter.loaiBds());
        addEqual(predicates, cb, root, "viTri", filter.viTri());
        addEqual(predicates, cb, root, "huong", filter.huong());
        addRange(predicates, cb, root, "dienTich", filter.dienTichTu(), filter.dienTichDen());
        addRange(predicates, cb, root, "gia", filter.giaTu(), filter.giaDen());
    }

    private static void addEqual(List<Predicate> predicates, CriteriaBuilder cb, Root<BatDongSan> root,
            String attribute, Object value) {
        if (value != null) {
            predicates.add(cb.equal(root.get(attribute), value));
        }
    }

    private static void addRange(List<Predicate> predicates, CriteriaBuilder cb, Root<BatDongSan> root,
            String attribute, BigDecimal from, BigDecimal to) {
        if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get(attribute), from));
        }
        if (to != null) {
            predicates.add(cb.lessThanOrEqualTo(root.<BigDecimal>get(attribute), to));
        }
    }

    private record ThuocTinhBdsFilter(
            LoaiBds loaiBds,
            ViTri viTri,
            Huong huong,
            BigDecimal dienTichTu,
            BigDecimal dienTichDen,
            BigDecimal giaTu,
            BigDecimal giaDen) {
    }
}
