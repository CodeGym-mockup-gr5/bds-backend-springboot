package com.codegym.bds_backend.nhanvien;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NhanVienRepository extends JpaRepository<NhanVien, Long> {
    Optional<NhanVien> findByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query(value = "SELECT COUNT(*) FROM nhan_vien WHERE LOWER(email) = LOWER(:email)",
            nativeQuery = true)
    long countEmailIgnoreCaseIncludingDeleted(@Param("email") String email);

    @Query(value = "SELECT COUNT(*) FROM nhan_vien WHERE LOWER(email) = LOWER(:email) AND id <> :id",
            nativeQuery = true)
    long countEmailIgnoreCaseAndIdNotIncludingDeleted(@Param("email") String email, @Param("id") Long id);

    default boolean existsEmailIgnoreCaseIncludingDeleted(String email) {
        return countEmailIgnoreCaseIncludingDeleted(email) > 0;
    }

    default boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id) {
        return countEmailIgnoreCaseAndIdNotIncludingDeleted(email, id) > 0;
    }

    boolean existsBySoDienThoai(String soDienThoai);

    boolean existsBySoDienThoaiAndIdNot(String soDienThoai, Long id);

    boolean existsByLaAdminTrue();

    @Query("SELECT nv FROM NhanVien nv "
            + "WHERE (:maNv IS NULL OR LOWER(nv.maNv) LIKE LOWER(CONCAT('%', :maNv, '%'))) "
            + "AND (:hoTen IS NULL OR LOWER(nv.hoTen) LIKE LOWER(CONCAT('%', :hoTen, '%'))) "
            + "AND (:chucVu IS NULL OR nv.chucVu = :chucVu) "
            + "AND (:email IS NULL OR LOWER(nv.email) LIKE LOWER(CONCAT('%', :email, '%')))")
    Page<NhanVien> searchNhanVien(
            @Param("maNv") String maNv,
            @Param("hoTen") String hoTen,
            @Param("chucVu") String chucVu,
            @Param("email") String email,
            Pageable pageable);

    long countByChucVu(String chucVu);

    List<NhanVien> findAllByLaAdminTrue();

    @Query("select t.nhanVien from TaiKhoan t where t.id = :taiKhoanId and t.nhanVien is not null")
    Optional<NhanVien> findByTaiKhoanId(@Param("taiKhoanId") Long taiKhoanId);
}
