package com.codegym.bds_backend.batdongsan;

import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BatDongSanRepository
        extends JpaRepository<BatDongSan, Long>, JpaSpecificationExecutor<BatDongSan> {

    @Override
    @EntityGraph(attributePaths = "khachHang")
    Page<BatDongSan> findAll(Specification<BatDongSan> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "khachHang")
    List<BatDongSan> findAll(Specification<BatDongSan> spec);

    Page<BatDongSan> findAllByOrderByNgayDangDescIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"khachHang", "hinhAnh", "duAn"})
    Optional<BatDongSan> findWithChiTietById(Long id);

    boolean existsByKhachHangIdAndTinhTrang(Long khachHangId, TinhTrangBds tinhTrang);

    long countByKhachHangIdAndTinhTrang(Long khachHangId, TinhTrangBds tinhTrang);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE BatDongSan b SET b.deletedAt = :deletedAt "
            + "WHERE b.khachHang.id = :khachHangId "
            + "AND b.tinhTrang = :tinhTrang "
            + "AND b.deletedAt IS NULL")
    int softDeleteByKhachHangIdAndTinhTrang(
            @Param("khachHangId") Long khachHangId,
            @Param("tinhTrang") TinhTrangBds tinhTrang,
            @Param("deletedAt") LocalDateTime deletedAt);

    @Query("SELECT COUNT(g) > 0 FROM GiaoDich g "
            + "WHERE g.batDongSan.id = :batDongSanId AND g.tinhTrang = :tinhTrang")
    boolean existsGiaoDichByBatDongSanIdAndTinhTrang(
            @Param("batDongSanId") Long batDongSanId,
            @Param("tinhTrang") TinhTrangGiaoDich tinhTrang);

    @Query("SELECT COUNT(g) > 0 FROM GiaoDich g WHERE g.batDongSan.id = :batDongSanId")
    boolean existsGiaoDichByBatDongSanId(@Param("batDongSanId") Long batDongSanId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE BatDongSan b SET b.deletedAt = :deletedAt "
            + "WHERE b.id = :id AND b.deletedAt IS NULL")
    int softDeleteById(@Param("id") Long id, @Param("deletedAt") LocalDateTime deletedAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BatDongSan b WHERE b.id = :id")
    Optional<BatDongSan> findByIdForUpdate(@Param("id") Long id);
}
