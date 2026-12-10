package com.codegym.bds_backend.duan;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HinhAnhDuAnRepository extends JpaRepository<HinhAnhDuAn, Long> {

    @Query("""
            SELECT h FROM HinhAnhDuAn h
            WHERE h.duAn.id IN :duAnIds
            ORDER BY h.duAn.id ASC, h.thuTu ASC, h.id ASC
            """)
    List<HinhAnhDuAn> findByDuAnIds(@Param("duAnIds") Collection<Long> duAnIds);
}
