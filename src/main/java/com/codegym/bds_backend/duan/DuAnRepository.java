package com.codegym.bds_backend.duan;

import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.duan.dto.DuAnLuaChonResponse;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DuAnRepository extends JpaRepository<DuAn, Long> {

    @Query("""
            SELECT d FROM DuAn d
            WHERE (:loaiHinh IS NULL OR d.loaiHinh = :loaiHinh)
              AND (:tinhTrang IS NULL OR d.tinhTrang = :tinhTrang)
              AND (:viTri IS NULL OR d.viTri = :viTri)
              AND (:pattern IS NULL
                   OR LOWER(d.ten) LIKE :pattern ESCAPE '!'
                   OR LOWER(d.maDuAn) LIKE :pattern ESCAPE '!'
                   OR LOWER(d.chuDauTu) LIKE :pattern ESCAPE '!'
                   OR LOWER(d.diaChi) LIKE :pattern ESCAPE '!')
            """)
    Page<DuAn> searchDuAn(
            @Param("loaiHinh") LoaiHinhDuAn loaiHinh,
            @Param("tinhTrang") TinhTrangDuAn tinhTrang,
            @Param("viTri") ViTri viTri,
            @Param("pattern") String pattern,
            Pageable pageable);

    List<DuAn> findByNoiBatTrueOrderByIdDesc();

    @EntityGraph(attributePaths = "hinhAnh")
    Optional<DuAn> findWithHinhAnhById(Long id);

    @Query("SELECT new com.codegym.bds_backend.duan.dto.DuAnLuaChonResponse(d.id, d.ten) "
            + "FROM DuAn d ORDER BY d.ten ASC, d.id ASC")
    List<DuAnLuaChonResponse> findLuaChonDuAn();

    @Query("SELECT COUNT(d) > 0 FROM DuAn d "
            + "WHERE LOWER(d.ten) = LOWER(:ten) AND (:idBoQua IS NULL OR d.id <> :idBoQua)")
    boolean existsTenDuAn(@Param("ten") String ten, @Param("idBoQua") Long idBoQua);

    @Query("""
            SELECT new com.codegym.bds_backend.duan.GiaDuAnRow(
                b.duAn.id, COUNT(b), MIN(b.gia), MAX(b.gia), SUM(b.giaM2))
            FROM BatDongSan b JOIN b.khachHang kh
            WHERE b.duAn.id IN :duAnIds
              AND b.tinhTrang = :tinhTrang
              AND kh.deletedAt IS NULL
            GROUP BY b.duAn.id
            """)
    List<GiaDuAnRow> findGiaTheoDuAn(
            @Param("duAnIds") Collection<Long> duAnIds, @Param("tinhTrang") TinhTrangBds tinhTrang);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE bat_dong_san SET du_an_id = NULL WHERE du_an_id = :duAnId", nativeQuery = true)
    int unlinkBatDongSan(@Param("duAnId") Long duAnId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE DuAn d SET d.deletedAt = :deletedAt WHERE d.id = :id AND d.deletedAt IS NULL")
    int softDeleteById(@Param("id") Long id, @Param("deletedAt") LocalDateTime deletedAt);

    @Query("SELECT COUNT(b) FROM BatDongSan b WHERE b.duAn.id = :duAnId AND b.tinhTrang = :tinhTrang")
    long countBatDongSan(@Param("duAnId") Long duAnId, @Param("tinhTrang") TinhTrangBds tinhTrang);
}
