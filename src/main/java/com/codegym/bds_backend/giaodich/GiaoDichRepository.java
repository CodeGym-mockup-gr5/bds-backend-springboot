package com.codegym.bds_backend.giaodich;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    /**
     * Transaction list in one query. Related tables use LEFT JOIN on purpose: their soft-delete filter then
     * only empties the related columns instead of hiding the transaction.
     *
     * @param pattern lower-case LIKE pattern escaped with '!', or null to list everything
     */
    @Query(value = """
            SELECT new com.codegym.bds_backend.giaodich.GiaoDichListRow(
                gd.id, gd.maGd, gd.moTa,
                nv.id, nv.maNv, nv.hoTen,
                km.id, km.maKh, km.hoTen,
                kb.id, kb.maKh, kb.hoTen,
                bds.id, bds.maBds,
                gd.soTien, gd.ngayGd, gd.tyLeHoaHong, gd.tinhTrang)
            FROM GiaoDich gd
            LEFT JOIN gd.nhanVien nv
            LEFT JOIN gd.khMua km
            LEFT JOIN gd.khBan kb
            LEFT JOIN gd.batDongSan bds
            WHERE :pattern IS NULL
               OR LOWER(gd.maGd) LIKE :pattern ESCAPE '!'
               OR LOWER(nv.maNv) LIKE :pattern ESCAPE '!'
               OR LOWER(nv.hoTen) LIKE :pattern ESCAPE '!'
               OR LOWER(km.maKh) LIKE :pattern ESCAPE '!'
               OR LOWER(km.hoTen) LIKE :pattern ESCAPE '!'
               OR LOWER(kb.maKh) LIKE :pattern ESCAPE '!'
               OR LOWER(kb.hoTen) LIKE :pattern ESCAPE '!'
               OR LOWER(bds.maBds) LIKE :pattern ESCAPE '!'
            """,
            countQuery = """
            SELECT COUNT(gd)
            FROM GiaoDich gd
            LEFT JOIN gd.nhanVien nv
            LEFT JOIN gd.khMua km
            LEFT JOIN gd.khBan kb
            LEFT JOIN gd.batDongSan bds
            WHERE :pattern IS NULL
               OR LOWER(gd.maGd) LIKE :pattern ESCAPE '!'
               OR LOWER(nv.maNv) LIKE :pattern ESCAPE '!'
               OR LOWER(nv.hoTen) LIKE :pattern ESCAPE '!'
               OR LOWER(km.maKh) LIKE :pattern ESCAPE '!'
               OR LOWER(km.hoTen) LIKE :pattern ESCAPE '!'
               OR LOWER(kb.maKh) LIKE :pattern ESCAPE '!'
               OR LOWER(kb.hoTen) LIKE :pattern ESCAPE '!'
               OR LOWER(bds.maBds) LIKE :pattern ESCAPE '!'
            """)
    Page<GiaoDichListRow> searchList(@Param("pattern") String pattern, Pageable pageable);

    /** Transaction detail in one query, with LEFT JOINs for the same reason as {@link #searchList}. */
    @Query("""
            SELECT new com.codegym.bds_backend.giaodich.GiaoDichDetailRow(
                gd.id, gd.maGd, gd.moTa,
                nv.id, nv.maNv, nv.hoTen,
                km.id, km.maKh, km.hoTen,
                kb.id, kb.maKh, kb.hoTen,
                gd.soTien, gd.ngayGd, gd.tyLeHoaHong, gd.tinhTrang,
                bds.id, bds.maBds, bds.loaiBds, bds.diaChi, bds.viTri, bds.huong,
                bds.dienTich, bds.ghiChu, bds.tinhTrang)
            FROM GiaoDich gd
            LEFT JOIN gd.nhanVien nv
            LEFT JOIN gd.khMua km
            LEFT JOIN gd.khBan kb
            LEFT JOIN gd.batDongSan bds
            WHERE gd.id = :id
            """)
    Optional<GiaoDichDetailRow> findDetailById(@Param("id") Long id);
}
