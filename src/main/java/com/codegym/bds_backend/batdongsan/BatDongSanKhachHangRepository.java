package com.codegym.bds_backend.batdongsan;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BatDongSanKhachHangRepository
        extends JpaRepository<BatDongSan, Long>, JpaSpecificationExecutor<BatDongSan> {

    @Override
    @EntityGraph(attributePaths = "khachHang")
    Page<BatDongSan> findAll(Specification<BatDongSan> spec, Pageable pageable);

    @Query("SELECT new com.codegym.bds_backend.batdongsan.SoLuongBdsTheoTinhTrang(b.tinhTrang, COUNT(b)) "
            + "FROM BatDongSan b WHERE b.khachHang.id = :khachHangId GROUP BY b.tinhTrang")
    List<SoLuongBdsTheoTinhTrang> countByKhachHangIdGroupByTinhTrang(@Param("khachHangId") Long khachHangId);
}
