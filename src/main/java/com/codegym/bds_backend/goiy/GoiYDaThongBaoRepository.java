package com.codegym.bds_backend.goiy;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GoiYDaThongBaoRepository extends JpaRepository<GoiYDaThongBao, Long> {

    @Query("select distinct n.khachHang.id from NhuCau n where n.id in "
            + "(select g.nhuCauId from GoiYDaThongBao g where g.batDongSanId = :batDongSanId)")
    List<Long> findKhachHangIdDaThongBao(@Param("batDongSanId") Long batDongSanId);

    long countByBatDongSanId(Long batDongSanId);
}
