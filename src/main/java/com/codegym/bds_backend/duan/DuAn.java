package com.codegym.bds_backend.duan;

import com.codegym.bds_backend.common.enums.ViTri;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "du_an")
@SQLDelete(sql = "UPDATE du_an SET deleted_at = NOW() WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
public class DuAn {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ma_du_an", length = 20)
    private String maDuAn;

    @Column(name = "ten", nullable = false, length = 150)
    private String ten;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "loai_hinh", nullable = false, length = 20)
    private LoaiHinhDuAn loaiHinh;

    @Column(name = "chu_dau_tu", length = 150)
    private String chuDauTu;

    @Column(name = "dia_chi", nullable = false)
    private String diaChi;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "vi_tri", nullable = false, length = 10)
    private ViTri viTri;

    @Column(name = "vi_do", precision = 10, scale = 7)
    private BigDecimal viDo;

    @Column(name = "kinh_do", precision = 10, scale = 7)
    private BigDecimal kinhDo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "tinh_trang", nullable = false, length = 20)
    private TinhTrangDuAn tinhTrang;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "nam_ban_giao")
    private Integer namBanGiao;

    @Column(name = "tong_dien_tich", precision = 10, scale = 2)
    private BigDecimal tongDienTich;

    @Column(name = "so_block")
    private Integer soBlock;

    @Column(name = "so_tang")
    private Integer soTang;

    @Column(name = "so_can")
    private Integer soCan;

    @Column(name = "dien_tich_tu", precision = 10, scale = 2)
    private BigDecimal dienTichTu;

    @Column(name = "dien_tich_den", precision = 10, scale = 2)
    private BigDecimal dienTichDen;

    @Column(name = "mo_ta_ngan", length = 300)
    private String moTaNgan;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "noi_dung", columnDefinition = "mediumtext")
    private String noiDung;

    @Column(name = "noi_bat", nullable = false)
    private boolean noiBat;

    @OneToMany(mappedBy = "duAn", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thuTu ASC")
    private List<HinhAnhDuAn> hinhAnh = new ArrayList<>();

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
