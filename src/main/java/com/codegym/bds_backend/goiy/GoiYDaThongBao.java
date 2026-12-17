package com.codegym.bds_backend.goiy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "goi_y_da_thong_bao")
@Getter
@Setter
@NoArgsConstructor
public class GoiYDaThongBao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nhu_cau_id", nullable = false)
    private Long nhuCauId;

    @Column(name = "bat_dong_san_id", nullable = false)
    private Long batDongSanId;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public GoiYDaThongBao(Long nhuCauId, Long batDongSanId) {
        this.nhuCauId = nhuCauId;
        this.batDongSanId = batDongSanId;
    }
}
