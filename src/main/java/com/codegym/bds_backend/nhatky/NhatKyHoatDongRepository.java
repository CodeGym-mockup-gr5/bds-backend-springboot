package com.codegym.bds_backend.nhatky;

import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NhatKyHoatDongRepository extends JpaRepository<NhatKyHoatDong, Long> {

    boolean existsByEventId(String eventId);

    @Query("select n from NhatKyHoatDong n "
            + "where (:hanhDong is null or n.hanhDong = :hanhDong) "
            + "and (:tuThoiDiem is null or n.thoiDiem >= :tuThoiDiem) "
            + "and (:denTruocThoiDiem is null or n.thoiDiem < :denTruocThoiDiem) "
            + "and (:tuKhoa is null "
            + "or lower(n.tenDangNhap) like :tuKhoa escape '!' "
            + "or lower(n.doiTuongId) like :tuKhoa escape '!' "
            + "or lower(n.moTa) like :tuKhoa escape '!')")
    Page<NhatKyHoatDong> findNhatKy(
            @Param("hanhDong") HanhDongNhatKy hanhDong,
            @Param("tuThoiDiem") LocalDateTime tuThoiDiem,
            @Param("denTruocThoiDiem") LocalDateTime denTruocThoiDiem,
            @Param("tuKhoa") String tuKhoa,
            Pageable pageable);
}
