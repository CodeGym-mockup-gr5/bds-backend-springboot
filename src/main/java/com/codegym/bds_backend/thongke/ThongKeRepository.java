package com.codegym.bds_backend.thongke;

import com.codegym.bds_backend.giaodich.GiaoDich;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import java.time.LocalDate;
import java.util.Collection;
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

    @Query("SELECT new com.codegym.bds_backend.thongke.ThongKeNamThangProjection("
            + "YEAR(g.ngayGd), MONTH(g.ngayGd), COUNT(g), SUM(g.loiNhuan)) "
            + "FROM GiaoDich g "
            + "WHERE g.tinhTrang = :tinhTrang AND YEAR(g.ngayGd) IN :danhSachNam "
            + "GROUP BY YEAR(g.ngayGd), MONTH(g.ngayGd)")
    List<ThongKeNamThangProjection> sumTheoNamThang(
            @Param("tinhTrang") TinhTrangGiaoDich tinhTrang,
            @Param("danhSachNam") Collection<Integer> danhSachNam);

    @Query(
            value = "SELECT nv.id AS nhanVienId, nv.ma_nv AS maNv, nv.ho_ten AS hoTen, "
                    + "COUNT(*) AS soGiaoDichThanhCong, SUM(g.so_tien) AS tongGiaTri, "
                    + "SUM(g.loi_nhuan) AS tongThuNhap "
                    + "FROM giao_dich g "
                    + "JOIN nhan_vien nv ON g.nhan_vien_id = nv.id "
                    + "WHERE g.deleted_at IS NULL "
                    + "AND g.tinh_trang = :tinhTrang "
                    + "AND g.ngay_gd >= :tuNgay "
                    + "AND g.ngay_gd < :denNgay "
                    + "GROUP BY nv.id, nv.ma_nv, nv.ho_ten "
                    + "ORDER BY tongThuNhap DESC, soGiaoDichThanhCong DESC, nv.id ASC",
            nativeQuery = true)
    List<ThongKeNhanVienProjection> sumTheoNhanVien(
            @Param("tinhTrang") String tinhTrang,
            @Param("tuNgay") LocalDate tuNgay,
            @Param("denNgay") LocalDate denNgay);

    @Query(
            value = "SELECT g.id AS id, g.ma_gd AS maGd, g.ngay_gd AS ngayGd, "
                    + "COALESCE(b.id, g.bat_dong_san_id) AS batDongSanId, "
                    + "b.vi_tri AS viTri, b.dia_chi AS diaChi, "
                    + "g.so_tien AS soTien, g.ty_le_hoa_hong AS tyLeHoaHong, g.loi_nhuan AS loiNhuan "
                    + "FROM giao_dich g "
                    + "LEFT JOIN bat_dong_san b ON g.bat_dong_san_id = b.id "
                    + "WHERE g.deleted_at IS NULL "
                    + "AND g.tinh_trang = :tinhTrang "
                    + "AND g.ngay_gd >= :tuNgay "
                    + "AND g.ngay_gd < :denNgay "
                    + "ORDER BY g.ngay_gd DESC, g.id DESC",
            countQuery = "SELECT COUNT(*) FROM giao_dich g "
                    + "WHERE g.deleted_at IS NULL "
                    + "AND g.tinh_trang = :tinhTrang "
                    + "AND g.ngay_gd >= :tuNgay "
                    + "AND g.ngay_gd < :denNgay",
            nativeQuery = true)
    Page<GiaoDichThongKeProjection> findChiTietGiaoDich(
            @Param("tinhTrang") String tinhTrang,
            @Param("tuNgay") LocalDate tuNgay,
            @Param("denNgay") LocalDate denNgay,
            Pageable pageable);
}
