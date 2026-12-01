package com.codegym.bds_backend.thongke;

import com.codegym.bds_backend.giaodich.GiaoDich;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ThongKeRepository extends JpaRepository<GiaoDich, Long> {
    @Query("SELECT DISTINCT YEAR(g.ngayGd) FROM GiaoDich g "
            + "WHERE g.tinhTrang = :tinhTrang ORDER BY YEAR(g.ngayGd) DESC")
    List<Integer> findDanhSachNamGiaoDich(@Param("tinhTrang") TinhTrangGiaoDich tinhTrang);

    @Query("SELECT new com.codegym.bds_backend.thongke.ThongKeKyProjection("
            + "COUNT(g), SUM(g.soTien), SUM(g.loiNhuan)) "
            + "FROM GiaoDich g "
            + "WHERE g.tinhTrang = :tinhTrang AND g.ngayGd >= :tuNgay AND g.ngayGd < :denNgay")
    ThongKeKyProjection sumTongHopTrongKy(
            @Param("tinhTrang") TinhTrangGiaoDich tinhTrang,
            @Param("tuNgay") LocalDate tuNgay,
            @Param("denNgay") LocalDate denNgay);

    @Query("SELECT new com.codegym.bds_backend.thongke.ThongKeThangProjection("
            + "MONTH(g.ngayGd), COUNT(g)) "
            + "FROM GiaoDich g "
            + "WHERE g.tinhTrang = :tinhTrang AND g.ngayGd >= :tuNgay AND g.ngayGd < :denNgay "
            + "GROUP BY MONTH(g.ngayGd) ORDER BY MONTH(g.ngayGd) ASC")
    List<ThongKeThangProjection> countTheoThangTrongNam(
            @Param("tinhTrang") TinhTrangGiaoDich tinhTrang,
            @Param("tuNgay") LocalDate tuNgay,
            @Param("denNgay") LocalDate denNgay);

    @Query(value = "SELECT new com.codegym.bds_backend.thongke.GiaoDichThongKeProjection("
            + "g.id, g.maGd, g.ngayGd, b.id, b.viTri, b.diaChi, g.soTien, g.tyLeHoaHong, g.loiNhuan) "
            + "FROM GiaoDich g LEFT JOIN g.batDongSan b "
            + "WHERE g.tinhTrang = :tinhTrang AND g.ngayGd >= :tuNgay AND g.ngayGd < :denNgay "
            + "ORDER BY g.ngayGd DESC, g.id DESC",
            countQuery = "SELECT COUNT(g) FROM GiaoDich g "
                    + "WHERE g.tinhTrang = :tinhTrang AND g.ngayGd >= :tuNgay AND g.ngayGd < :denNgay")
    Page<GiaoDichThongKeProjection> findChiTietGiaoDich(
            @Param("tinhTrang") TinhTrangGiaoDich tinhTrang,
            @Param("tuNgay") LocalDate tuNgay,
            @Param("denNgay") LocalDate denNgay,
            Pageable pageable);
}
