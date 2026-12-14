package com.codegym.bds_backend.hoithoai;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HoiThoaiRepository extends JpaRepository<HoiThoai, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO hoi_thoai (khach_hang_id, bat_dong_san_id) VALUES (:khachHangId, :batDongSanId)
            ON DUPLICATE KEY UPDATE id = id
            """, nativeQuery = true)
    void insertNeuChuaCo(@Param("khachHangId") Long khachHangId, @Param("batDongSanId") Long batDongSanId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HoiThoai h WHERE h.khachHang.id = :khachHangId AND h.batDongSan.id = :batDongSanId")
    Optional<HoiThoai> findForUpdateByKhachHangIdAndBatDongSanId(
            @Param("khachHangId") Long khachHangId, @Param("batDongSanId") Long batDongSanId);

    @Query("""
            SELECT COUNT(h) > 0 FROM HoiThoai h JOIN h.batDongSan b
            WHERE h.id = :id AND b.deletedAt IS NULL
            """)
    boolean existsBatDongSanChuaXoa(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HoiThoai h WHERE h.id = :id")
    Optional<HoiThoai> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
            SELECT h FROM HoiThoai h
            JOIN FETCH h.batDongSan b
            JOIN FETCH b.khachHang
            JOIN FETCH h.khachHang
            LEFT JOIN FETCH h.nhanVien
            WHERE b.deletedAt IS NULL AND (:khachHangId IS NULL OR h.khachHang.id = :khachHangId)
            ORDER BY h.tinNhanCuoiLuc DESC NULLS LAST, h.id DESC
            """,
            countQuery = """
            SELECT COUNT(h) FROM HoiThoai h JOIN h.batDongSan b
            WHERE b.deletedAt IS NULL AND (:khachHangId IS NULL OR h.khachHang.id = :khachHangId)
            """)
    Page<HoiThoai> findHoiThoai(@Param("khachHangId") Long khachHangId, Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(h.khachChuaDoc), 0) FROM HoiThoai h JOIN h.batDongSan b
            WHERE b.deletedAt IS NULL AND h.khachHang.id = :khachHangId
            """)
    long sumKhachChuaDoc(@Param("khachHangId") Long khachHangId);

    @Query("""
            SELECT COALESCE(SUM(h.noiBoChuaDoc), 0) FROM HoiThoai h JOIN h.batDongSan b
            WHERE b.deletedAt IS NULL
            """)
    long sumNoiBoChuaDoc();

    @Query("SELECT t.id FROM TaiKhoan t JOIN t.nhanVien nv WHERE nv.deletedAt IS NULL")
    List<Long> findTaiKhoanIdNhanVien();
}
