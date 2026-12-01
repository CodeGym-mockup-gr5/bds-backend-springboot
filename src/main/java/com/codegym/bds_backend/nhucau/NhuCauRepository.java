package com.codegym.bds_backend.nhucau;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NhuCauRepository extends JpaRepository<NhuCau, Long>, JpaSpecificationExecutor<NhuCau> {
    @Override
    @EntityGraph(attributePaths = "khachHang")
    Page<NhuCau> findAll(Specification<NhuCau> spec, Pageable pageable);

    @Query("select n from NhuCau n join fetch n.khachHang where n.id = :id")
    Optional<NhuCau> findWithKhachHangById(@Param("id") Long id);

    long countByTrangThai(TrangThaiNhuCau trangThai);
}
