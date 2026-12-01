package com.codegym.bds_backend.giaodich;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface GiaoDichRepository extends JpaRepository<GiaoDich, Long>, JpaSpecificationExecutor<GiaoDich> {

    @Override
    @EntityGraph(attributePaths = {"nhanVien", "khMua", "khBan", "batDongSan"})
    Page<GiaoDich> findAll(Specification<GiaoDich> spec, Pageable pageable);
}
