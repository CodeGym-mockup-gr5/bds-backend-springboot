package com.codegym.bds_backend.giaodich;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GiaoDichRepository extends JpaRepository<GiaoDich, Long> {
    @Query("SELECT COUNT(gd) > 0 FROM GiaoDich gd "
            + "WHERE gd.tinhTrang = :tinhTrang "
            + "AND (gd.khMua.id = :khachHangId OR gd.khBan.id = :khachHangId)")
    boolean existsByKhachHangAndTinhTrang(
            @Param("khachHangId") Long khachHangId,
            @Param("tinhTrang") TinhTrangGiaoDich tinhTrang);

    @Query("SELECT COUNT(gd) > 0 FROM GiaoDich gd "
            + "WHERE gd.khMua.id = :khachHangId OR gd.khBan.id = :khachHangId")
    boolean existsByKhachHangId(@Param("khachHangId") Long khachHangId);
}
