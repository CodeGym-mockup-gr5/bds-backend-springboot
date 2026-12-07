package com.codegym.bds_backend.chucvu;

import com.codegym.bds_backend.chucvu.dto.ChucVuResponse;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ChucVuRepository extends JpaRepository<ChucVu, Long> {
    @Query("SELECT new com.codegym.bds_backend.chucvu.dto.ChucVuResponse(cv.id, cv.ma, cv.ten, COUNT(nv.id)) "
            + "FROM ChucVu cv LEFT JOIN NhanVien nv ON nv.chucVu = cv.ma AND nv.deletedAt IS NULL "
            + "WHERE cv.deletedAt IS NULL "
            + "GROUP BY cv.id, cv.ma, cv.ten "
            + "ORDER BY cv.ten ASC, cv.id ASC")
    List<ChucVuResponse> findDanhSachChucVu();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT cv FROM ChucVu cv ORDER BY cv.id")
    List<ChucVu> findAllForUpdate();

    Optional<ChucVu> findByIdAndDeletedAtIsNull(Long id);

    Optional<ChucVu> findByMa(String ma);

    boolean existsByMaAndDeletedAtIsNull(String ma);

    List<ChucVu> findByMaIn(Collection<String> maList);
}
