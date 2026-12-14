package com.codegym.bds_backend.hoithoai;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TinNhanRepository extends JpaRepository<TinNhan, Long> {
    @Query(value = """
            SELECT t FROM TinNhan t
            JOIN FETCH t.nguoiGui g
            LEFT JOIN FETCH g.nhanVien
            LEFT JOIN FETCH g.khachHang
            WHERE t.hoiThoai.id = :hoiThoaiId
            ORDER BY t.id DESC
            """,
            countQuery = "SELECT COUNT(t) FROM TinNhan t WHERE t.hoiThoai.id = :hoiThoaiId")
    Page<TinNhan> findByHoiThoaiId(@Param("hoiThoaiId") Long hoiThoaiId, Pageable pageable);
}
