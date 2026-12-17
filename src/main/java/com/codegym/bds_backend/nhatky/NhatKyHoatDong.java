package com.codegym.bds_backend.nhatky;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "nhat_ky_hoat_dong")
@Getter
@Setter
@NoArgsConstructor
public class NhatKyHoatDong {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    @Column(name = "thoi_diem", nullable = false)
    private LocalDateTime thoiDiem;

    @Column(name = "tai_khoan_id")
    private Long taiKhoanId;

    @Column(name = "ten_dang_nhap", length = 100)
    private String tenDangNhap;

    @Column(name = "vai_tro", length = 20)
    private String vaiTro;

    @Enumerated(EnumType.STRING)
    @Column(name = "hanh_dong", nullable = false, length = 30)
    private HanhDongNhatKy hanhDong;

    @Column(name = "doi_tuong", length = 30)
    private String doiTuong;

    @Column(name = "doi_tuong_id", length = 50)
    private String doiTuongId;

    @Column(name = "mo_ta", length = 500)
    private String moTa;

    @Column(name = "request_id", length = 64)
    private String requestId;
}
