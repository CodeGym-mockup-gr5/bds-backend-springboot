package com.codegym.bds_backend.thongbao;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ThongBaoNguoiDungRepository extends JpaRepository<ThongBaoNguoiDung, Long> {

    @Query(
            value = "select tbnd from ThongBaoNguoiDung tbnd "
                    + "join fetch tbnd.thongBao tb "
                    + "left join fetch tb.nguoiTao "
                    + "where tbnd.taiKhoan.id = :taiKhoanId "
                    + "and tb.deletedAt is null "
                    + "and (:chiChuaDoc = false or tbnd.daXem = false) "
                    + "order by tb.ngay desc, tb.id desc",
            countQuery = "select count(tbnd) from ThongBaoNguoiDung tbnd "
                    + "join tbnd.thongBao tb "
                    + "where tbnd.taiKhoan.id = :taiKhoanId "
                    + "and tb.deletedAt is null "
                    + "and (:chiChuaDoc = false or tbnd.daXem = false)")
    Page<ThongBaoNguoiDung> findByTaiKhoanId(
            @Param("taiKhoanId") Long taiKhoanId,
            @Param("chiChuaDoc") boolean chiChuaDoc,
            Pageable pageable);

    @Query("select count(tbnd) from ThongBaoNguoiDung tbnd "
            + "join tbnd.thongBao tb "
            + "where tbnd.taiKhoan.id = :taiKhoanId "
            + "and tbnd.daXem = false "
            + "and tb.deletedAt is null")
    long countChuaDocByTaiKhoanId(@Param("taiKhoanId") Long taiKhoanId);

    @Query("select tbnd from ThongBaoNguoiDung tbnd "
            + "join fetch tbnd.thongBao tb "
            + "left join fetch tb.nguoiTao "
            + "where tb.id = :thongBaoId "
            + "and tbnd.taiKhoan.id = :taiKhoanId "
            + "and tb.deletedAt is null")
    Optional<ThongBaoNguoiDung> findByThongBaoIdAndTaiKhoanId(
            @Param("thongBaoId") Long thongBaoId,
            @Param("taiKhoanId") Long taiKhoanId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update ThongBaoNguoiDung tbnd "
            + "set tbnd.daXem = true, tbnd.xemLuc = :xemLuc "
            + "where tbnd.taiKhoan.id = :taiKhoanId "
            + "and tbnd.daXem = false "
            + "and tbnd.thongBao.id in (select tb.id from ThongBao tb where tb.deletedAt is null)")
    int markAllDaDocByTaiKhoanId(
            @Param("taiKhoanId") Long taiKhoanId,
            @Param("xemLuc") LocalDateTime xemLuc);
}
