package com.codegym.bds_backend.hoithoai;

import com.codegym.bds_backend.batdongsan.BatDongSan;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.NhanVien;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "hoi_thoai")
@Getter
@Setter
@NoArgsConstructor
public class HoiThoai {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private KhachHang khachHang;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bat_dong_san_id", nullable = false)
    private BatDongSan batDongSan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_vien_id")
    private NhanVien nhanVien;

    @Column(name = "tin_nhan_cuoi", length = 1000)
    private String tinNhanCuoi;

    @Column(name = "tin_nhan_cuoi_luc")
    private LocalDateTime tinNhanCuoiLuc;

    @Column(name = "khach_chua_doc", nullable = false)
    private int khachChuaDoc;

    @Column(name = "noi_bo_chua_doc", nullable = false)
    private int noiBoChuaDoc;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;
}
