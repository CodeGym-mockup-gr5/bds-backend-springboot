package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.nhucau.NhuCau;
import com.codegym.bds_backend.nhucau.TrangThaiNhuCau;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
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
     * Transaction list, newest first. Native on purpose, like ThongKeRepository: only giao_dich is filtered on
     * deleted_at, so soft-deleted staff, customers and properties keep their codes and names in the history
     * and can still be searched (Q10). Pass an unsorted Pageable; the order is fixed in the query.
     *
     * @param pattern lower-case LIKE pattern escaped with '!', or null to list everything
     * @param tinhTrang enum name of TinhTrangGiaoDich, or null for every status
     * @param tuNgay first transaction date included, or null
     * @param denNgay last transaction date included, or null
     */
    @Query(value = """
            SELECT g.id AS id, g.ma_gd AS maGd, g.mo_ta AS moTa,
                   nv.id AS nhanVienId, nv.ma_nv AS maNv, nv.ho_ten AS tenNhanVien,
                   km.id AS benMuaId, km.ma_kh AS maKhMua, km.ho_ten AS tenBenMua,
                   kb.id AS benBanId, kb.ma_kh AS maKhBan, kb.ho_ten AS tenBenBan,
                   b.id AS batDongSanId, b.ma_bds AS maBds,
                   g.so_tien AS soTien, g.ngay_gd AS ngayGd, g.ty_le_hoa_hong AS tyLeHoaHong,
                   g.tinh_trang AS tinhTrang
            FROM giao_dich g
            LEFT JOIN nhan_vien nv ON nv.id = g.nhan_vien_id
            LEFT JOIN khach_hang km ON km.id = g.kh_mua_id
            LEFT JOIN khach_hang kb ON kb.id = g.kh_ban_id
            LEFT JOIN bat_dong_san b ON b.id = g.bat_dong_san_id
            WHERE g.deleted_at IS NULL
              AND (:pattern IS NULL
                   OR LOWER(g.ma_gd) LIKE :pattern ESCAPE '!'
                   OR LOWER(nv.ma_nv) LIKE :pattern ESCAPE '!'
                   OR LOWER(nv.ho_ten) LIKE :pattern ESCAPE '!'
                   OR LOWER(km.ma_kh) LIKE :pattern ESCAPE '!'
                   OR LOWER(km.ho_ten) LIKE :pattern ESCAPE '!'
                   OR LOWER(kb.ma_kh) LIKE :pattern ESCAPE '!'
                   OR LOWER(kb.ho_ten) LIKE :pattern ESCAPE '!'
                   OR LOWER(b.ma_bds) LIKE :pattern ESCAPE '!')
              AND (:tinhTrang IS NULL OR g.tinh_trang = :tinhTrang)
              AND (:tuNgay IS NULL OR g.ngay_gd >= :tuNgay)
              AND (:denNgay IS NULL OR g.ngay_gd <= :denNgay)
            ORDER BY g.ngay_gd DESC, g.id DESC
            """,
            countQuery = """
            SELECT COUNT(*)
            FROM giao_dich g
            LEFT JOIN nhan_vien nv ON nv.id = g.nhan_vien_id
            LEFT JOIN khach_hang km ON km.id = g.kh_mua_id
            LEFT JOIN khach_hang kb ON kb.id = g.kh_ban_id
            LEFT JOIN bat_dong_san b ON b.id = g.bat_dong_san_id
            WHERE g.deleted_at IS NULL
              AND (:pattern IS NULL
                   OR LOWER(g.ma_gd) LIKE :pattern ESCAPE '!'
                   OR LOWER(nv.ma_nv) LIKE :pattern ESCAPE '!'
                   OR LOWER(nv.ho_ten) LIKE :pattern ESCAPE '!'
                   OR LOWER(km.ma_kh) LIKE :pattern ESCAPE '!'
                   OR LOWER(km.ho_ten) LIKE :pattern ESCAPE '!'
                   OR LOWER(kb.ma_kh) LIKE :pattern ESCAPE '!'
                   OR LOWER(kb.ho_ten) LIKE :pattern ESCAPE '!'
                   OR LOWER(b.ma_bds) LIKE :pattern ESCAPE '!')
              AND (:tinhTrang IS NULL OR g.tinh_trang = :tinhTrang)
              AND (:tuNgay IS NULL OR g.ngay_gd >= :tuNgay)
              AND (:denNgay IS NULL OR g.ngay_gd <= :denNgay)
            """,
            nativeQuery = true)
    Page<GiaoDichListRow> searchList(@Param("pattern") String pattern,
                                     @Param("tinhTrang") String tinhTrang,
                                     @Param("tuNgay") LocalDate tuNgay,
                                     @Param("denNgay") LocalDate denNgay,
                                     Pageable pageable);

    /**
     * Transaction detail (SRS 5.8.2). Native for the same reason as {@link #searchList}: only giao_dich is
     * filtered on deleted_at, so soft-deleted staff, customers and the property still show their information.
     */
    @Query(value = """
            SELECT g.id AS id, g.ma_gd AS maGd, g.mo_ta AS moTa,
                   nv.id AS nhanVienId, nv.ma_nv AS maNv, nv.ho_ten AS tenNhanVien,
                   km.id AS benMuaId, km.ma_kh AS maKhMua, km.ho_ten AS tenBenMua,
                   kb.id AS benBanId, kb.ma_kh AS maKhBan, kb.ho_ten AS tenBenBan,
                   b.id AS batDongSanId, b.ma_bds AS maBds,
                   g.so_tien AS soTien, g.ngay_gd AS ngayGd, g.ty_le_hoa_hong AS tyLeHoaHong,
                   g.tinh_trang AS tinhTrang,
                   b.loai_bds AS loaiBds, b.dia_chi AS diaChi, b.vi_tri AS viTri, b.huong AS huong,
                   b.dien_tich AS dienTich, b.ghi_chu AS ghiChu, b.tinh_trang AS tinhTrangBds
            FROM giao_dich g
            LEFT JOIN nhan_vien nv ON nv.id = g.nhan_vien_id
            LEFT JOIN khach_hang km ON km.id = g.kh_mua_id
            LEFT JOIN khach_hang kb ON kb.id = g.kh_ban_id
            LEFT JOIN bat_dong_san b ON b.id = g.bat_dong_san_id
            WHERE g.id = :id AND g.deleted_at IS NULL
            """, nativeQuery = true)
    Optional<GiaoDichDetailRow> findDetailById(@Param("id") Long id);

    /** Loads a transaction with a row lock, so a concurrent status change cannot slip past the delete checks. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT gd FROM GiaoDich gd WHERE gd.id = :id")
    Optional<GiaoDich> findByIdForUpdate(@Param("id") Long id);

    /**
     * Property of a new transaction, by its code, with a row lock. Two transactions for the same property
     * cannot then both turn it into Đã bán at the same time. Plain equality keeps the unique index on ma_bds
     * usable, so only that row is locked; the utf8mb4_unicode_ci collation already ignores case.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BatDongSan b WHERE b.maBds = :maBds")
    Optional<BatDongSan> findBatDongSanForUpdate(@Param("maBds") String maBds);

    /**
     * Approved demands for the transaction suggestions (SRS 5.8.5), with their customer. The inner join also
     * leaves out demands whose customer was soft-deleted; soft-deleted demands are filtered by NhuCau itself.
     */
    @Query("SELECT nc FROM NhuCau nc JOIN FETCH nc.khachHang WHERE nc.trangThai = :trangThai")
    List<NhuCau> findNhuCauTheoTrangThai(@Param("trangThai") TrangThaiNhuCau trangThai);

    /** Buyer and property pairs that already have a transaction in one of the given statuses. */
    @Query("SELECT DISTINCT new com.codegym.bds_backend.giaodich.CapMuaBan(gd.khMua.id, gd.batDongSan.id) "
            + "FROM GiaoDich gd WHERE gd.tinhTrang IN :tinhTrang")
    List<CapMuaBan> findCapMuaBanTheoTinhTrang(@Param("tinhTrang") Collection<TinhTrangGiaoDich> tinhTrang);

    /** E4: once one transaction of a property succeeds, its other transactions in progress fail. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE GiaoDich gd SET gd.tinhTrang = :thatBai "
            + "WHERE gd.batDongSan.id = :batDongSanId AND gd.id <> :giaoDichId "
            + "AND gd.tinhTrang = :dangXuLy AND gd.deletedAt IS NULL")
    int markOtherInProgressAsFailed(
            @Param("batDongSanId") Long batDongSanId,
            @Param("giaoDichId") Long giaoDichId,
            @Param("dangXuLy") TinhTrangGiaoDich dangXuLy,
            @Param("thatBai") TinhTrangGiaoDich thatBai);
}
