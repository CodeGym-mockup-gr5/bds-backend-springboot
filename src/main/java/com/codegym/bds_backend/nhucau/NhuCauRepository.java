package com.codegym.bds_backend.nhucau;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NhuCauRepository extends JpaRepository<NhuCau, Long>, JpaSpecificationExecutor<NhuCau> {
    @Override
    @EntityGraph(attributePaths = "khachHang")
    Page<NhuCau> findAll(Specification<NhuCau> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "khachHang")
    List<NhuCau> findAll(Specification<NhuCau> spec);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from NhuCau n join fetch n.khachHang where n.id = :id")
    Optional<NhuCau> findForUpdateWithKhachHangById(@Param("id") Long id);

    @Query("select new com.codegym.bds_backend.nhucau.SoLuongTheoTrangThai(n.trangThai, count(n)) "
            + "from NhuCau n group by n.trangThai")
    List<SoLuongTheoTrangThai> countNhuCauGroupByTrangThai();

    long countByKhachHangId(Long khachHangId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE NhuCau n SET n.deletedAt = :deletedAt "
            + "WHERE n.khachHang.id = :khachHangId AND n.deletedAt IS NULL")
    int softDeleteByKhachHangId(
            @Param("khachHangId") Long khachHangId,
            @Param("deletedAt") LocalDateTime deletedAt);
}
