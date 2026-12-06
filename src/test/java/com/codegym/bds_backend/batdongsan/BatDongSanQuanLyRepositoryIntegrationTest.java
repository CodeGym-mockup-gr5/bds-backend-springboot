package com.codegym.bds_backend.batdongsan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codegym.bds_backend.auth.TaiKhoan;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLyItemResponse;
import com.codegym.bds_backend.batdongsan.dto.BatDongSanQuanLySearchRequest;
import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.TrangThaiDuyet;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.BusinessException;
import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.GiaoDich;
import com.codegym.bds_backend.giaodich.TinhTrangGiaoDich;
import com.codegym.bds_backend.khachhang.KhachHang;
import com.codegym.bds_backend.nhanvien.ChucVu;
import com.codegym.bds_backend.nhanvien.NhanVien;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class BatDongSanQuanLyRepositoryIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private BatDongSanQuanLyService batDongSanQuanLyService;

    @Autowired
    private BatDongSanRepository batDongSanRepository;

    private Long adminTaiKhoanId;
    private Long staffTaiKhoanId;
    private Long bdsCoSanKhongGdId;
    private Long bdsDaBanId;
    private Long bdsCoGdDangXuLyId;
    private Long bdsCoGdThatBaiId;

    @BeforeEach
    void setUp() {
        NhanVien admin = taoNhanVien("Admin 102", "0988102001", "admin102@example.com", true);
        adminTaiKhoanId = taoTaiKhoan("tk_admin_102", admin, null).getId();

        NhanVien staff = taoNhanVien("Staff 102", "0988102002", "staff102@example.com", false);
        staffTaiKhoanId = taoTaiKhoan("tk_staff_102", staff, null).getId();

        KhachHang khBan1 = taoKhachHang("KH9801", "Lê Văn Bán", "0988102101", false, true);
        KhachHang khBan2 = taoKhachHang("KH9802", "Trần Thị Chủ", "0988102102", false, true);
        KhachHang khMua = taoKhachHang("KH9803", "Phạm Văn Mua", "0988102103", true, false);

        BatDongSan bdsCoSan = taoBds("BDS9801", khBan1, TinhTrangBds.CO_SAN, LocalDate.of(2026, 11, 20));
        bdsCoSanKhongGdId = bdsCoSan.getId();
        taoHinhAnh(bdsCoSan, "/uploads/bds/9801-1.jpg", 0);

        BatDongSan bdsDaBan = taoBds("BDS9802", khBan1, TinhTrangBds.DA_BAN, LocalDate.of(2026, 11, 21));
        bdsDaBanId = bdsDaBan.getId();

        BatDongSan bdsDangXuLy = taoBds("BDS9803", khBan2, TinhTrangBds.CO_SAN, LocalDate.of(2026, 11, 22));
        bdsCoGdDangXuLyId = bdsDangXuLy.getId();
        taoGiaoDich("GD9801", staff, khMua, khBan2, bdsDangXuLy, TinhTrangGiaoDich.DANG_XU_LY);

        BatDongSan bdsThatBai = taoBds("BDS9804", khBan2, TinhTrangBds.CO_SAN, LocalDate.of(2026, 11, 23));
        bdsCoGdThatBaiId = bdsThatBai.getId();
        taoGiaoDich("GD9802", staff, khMua, khBan2, bdsThatBai, TinhTrangGiaoDich.THAT_BAI);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldFilterByMaBdsMaKhAndMultiTinhTrangWithLikeEscape() {
        PageResponse<BatDongSanQuanLyItemResponse> theoMaBds =
                batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                        staffTaiKhoanId,
                        timTheoMa("bds980", null, null));
        assertThat(theoMaBds.totalElements()).isEqualTo(4L);
        assertThat(theoMaBds.content()).extracting(BatDongSanQuanLyItemResponse::maBds)
                .containsExactly("BDS9804", "BDS9803", "BDS9802", "BDS9801");

        PageResponse<BatDongSanQuanLyItemResponse> theoMaKhVaTrangThai =
                batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                        staffTaiKhoanId,
                        timTheoMa(null, "kh9801", Set.of(TinhTrangBds.CO_SAN)));
        assertThat(theoMaKhVaTrangThai.totalElements()).isEqualTo(1L);
        assertThat(theoMaKhVaTrangThai.content().get(0).maBds()).isEqualTo("BDS9801");

        PageResponse<BatDongSanQuanLyItemResponse> caHaiTrangThai =
                batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                        adminTaiKhoanId,
                        timTheoMa(null, "kh9801", Set.of(TinhTrangBds.CO_SAN, TinhTrangBds.DA_BAN)));
        assertThat(caHaiTrangThai.totalElements()).isEqualTo(2L);

        PageResponse<BatDongSanQuanLyItemResponse> wildcard =
                batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(
                        staffTaiKhoanId,
                        timTheoMa("%", null, null));
        assertThat(wildcard.totalElements()).isZero();
    }

    @Test
    void shouldFilterByEachPropertyAttribute() {
        taoBdsKhacThuocTinh();

        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh().loaiBds(LoaiBds.DAT))))
                .containsExactly("BDS9806", "BDS9805");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh().viTri(ViTri.NGOAI_O))))
                .containsExactly("BDS9805");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh().huong(Huong.NAM))))
                .containsExactly("BDS9806");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh().dienTichTu("100"))))
                .containsExactly("BDS9806", "BDS9804", "BDS9803", "BDS9802", "BDS9801");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh().dienTichDen("100"))))
                .containsExactly("BDS9805", "BDS9804", "BDS9803", "BDS9802", "BDS9801");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh().giaTu("5000000000"))))
                .containsExactly("BDS9806");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh().giaDen("1000000000"))))
                .containsExactly("BDS9805");
    }

    @Test
    void shouldCombinePropertyAttributeFiltersWithExistingFilters() {
        taoBdsKhacThuocTinh();

        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh()
                .dienTichTu("60").dienTichDen("150").giaTu("2000000000").giaDen("4000000000"))))
                .containsExactly("BDS9804", "BDS9803", "BDS9802", "BDS9801");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh()
                .loaiBds(LoaiBds.DAT).tinhTrang(Set.of(TinhTrangBds.CO_SAN)))))
                .containsExactly("BDS9805");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh()
                .maKh("kh9801").loaiBds(LoaiBds.NHA_O).giaDen("3000000000")
                .tinhTrang(Set.of(TinhTrangBds.DA_BAN)))))
                .containsExactly("BDS9802");
        assertThat(maBdsCua(timTheoThuocTinh(new ThuocTinh()
                .loaiBds(LoaiBds.DAT).viTri(ViTri.TRUNG_TAM).huong(Huong.NAM)
                .dienTichTu("150").giaTu("5000000000"))))
                .containsExactly("BDS9806");
        assertThat(timTheoThuocTinh(new ThuocTinh().loaiBds(LoaiBds.DAT).viTri(ViTri.NGOAI_O).huong(Huong.NAM))
                .totalElements()).isZero();
    }

    @Test
    void shouldReturnLoaiBdsDienTichAndGiaInResponse() {
        taoBdsKhacThuocTinh();

        BatDongSanQuanLyItemResponse item = timTheoThuocTinh(new ThuocTinh().viTri(ViTri.NGOAI_O)).content().get(0);

        assertThat(item.loaiBds()).isEqualTo(LoaiBds.DAT);
        assertThat(item.dienTich()).isEqualByComparingTo("50");
        assertThat(item.gia()).isEqualByComparingTo("1000000000");
    }

    @Test
    void shouldRejectRangeWhenFromGreaterThanTo() {
        assertThatThrownBy(() -> timTheoThuocTinh(new ThuocTinh().dienTichTu("150").dienTichDen("100")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Khoảng diện tích không hợp lệ");
        assertThatThrownBy(() -> timTheoThuocTinh(new ThuocTinh().giaTu("5000000000").giaDen("1000000000")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Khoảng giá không hợp lệ");
    }

    @Test
    void shouldSoftDeleteAvailablePropertyWithoutRemovingImagesAndEnforceConflictRules() {
        assertThatThrownBy(() -> batDongSanQuanLyService.deleteBatDongSan(adminTaiKhoanId, bdsDaBanId))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);

        assertThatThrownBy(() -> batDongSanQuanLyService.deleteBatDongSan(adminTaiKhoanId, bdsCoGdDangXuLyId))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);

        assertThatThrownBy(() -> batDongSanQuanLyService.deleteBatDongSan(adminTaiKhoanId, bdsCoGdThatBaiId))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);

        batDongSanQuanLyService.deleteBatDongSan(adminTaiKhoanId, bdsCoSanKhongGdId);
        entityManager.flush();
        entityManager.clear();

        assertThat(batDongSanRepository.findById(bdsCoSanKhongGdId)).isEmpty();
        Number imageCount = (Number) entityManager
                .createNativeQuery("SELECT COUNT(*) FROM hinh_anh_bds WHERE bat_dong_san_id = :id")
                .setParameter("id", bdsCoSanKhongGdId)
                .getSingleResult();
        assertThat(imageCount.longValue()).isEqualTo(1L);
    }

    private BatDongSanQuanLySearchRequest timTheoMa(String maBds, String maKh, Set<TinhTrangBds> tinhTrang) {
        return new BatDongSanQuanLySearchRequest(
                maBds, maKh, tinhTrang, null, null, null, null, null, null, null, 0, 10, null);
    }

    private PageResponse<BatDongSanQuanLyItemResponse> timTheoThuocTinh(ThuocTinh thuocTinh) {
        return batDongSanQuanLyService.findDanhSachBatDongSanQuanLy(adminTaiKhoanId, thuocTinh.toRequest());
    }

    private static List<String> maBdsCua(PageResponse<BatDongSanQuanLyItemResponse> page) {
        return page.content().stream().map(BatDongSanQuanLyItemResponse::maBds).toList();
    }

    private void taoBdsKhacThuocTinh() {
        KhachHang khBan = taoKhachHang("KH9804", "Đỗ Thị Đất", "0988102104", false, true);
        BatDongSan bdsDatNgoaiO = taoBds("BDS9805", khBan, TinhTrangBds.CO_SAN, LocalDate.of(2026, 11, 24));
        capNhatThuocTinh(bdsDatNgoaiO, ViTri.NGOAI_O, Huong.TAY, "50", "1000000000");
        BatDongSan bdsDatTrungTam = taoBds("BDS9806", khBan, TinhTrangBds.DA_BAN, LocalDate.of(2026, 11, 25));
        capNhatThuocTinh(bdsDatTrungTam, ViTri.TRUNG_TAM, Huong.NAM, "200", "8000000000");
        entityManager.flush();
        entityManager.clear();
    }

    private static void capNhatThuocTinh(BatDongSan bds, ViTri viTri, Huong huong, String dienTich, String gia) {
        bds.setLoaiBds(LoaiBds.DAT);
        bds.setViTri(viTri);
        bds.setHuong(huong);
        bds.setDienTich(new BigDecimal(dienTich));
        bds.setGia(new BigDecimal(gia));
    }

    private static final class ThuocTinh {
        private String maKh;
        private Set<TinhTrangBds> tinhTrang;
        private LoaiBds loaiBds;
        private ViTri viTri;
        private Huong huong;
        private BigDecimal dienTichTu;
        private BigDecimal dienTichDen;
        private BigDecimal giaTu;
        private BigDecimal giaDen;

        ThuocTinh maKh(String value) {
            maKh = value;
            return this;
        }

        ThuocTinh tinhTrang(Set<TinhTrangBds> value) {
            tinhTrang = value;
            return this;
        }

        ThuocTinh loaiBds(LoaiBds value) {
            loaiBds = value;
            return this;
        }

        ThuocTinh viTri(ViTri value) {
            viTri = value;
            return this;
        }

        ThuocTinh huong(Huong value) {
            huong = value;
            return this;
        }

        ThuocTinh dienTichTu(String value) {
            dienTichTu = new BigDecimal(value);
            return this;
        }

        ThuocTinh dienTichDen(String value) {
            dienTichDen = new BigDecimal(value);
            return this;
        }

        ThuocTinh giaTu(String value) {
            giaTu = new BigDecimal(value);
            return this;
        }

        ThuocTinh giaDen(String value) {
            giaDen = new BigDecimal(value);
            return this;
        }

        BatDongSanQuanLySearchRequest toRequest() {
            return new BatDongSanQuanLySearchRequest(
                    "bds98", maKh, tinhTrang, loaiBds, viTri, huong,
                    dienTichTu, dienTichDen, giaTu, giaDen, 0, 10, null);
        }
    }

    private NhanVien taoNhanVien(String hoTen, String sdt, String email, boolean laAdmin) {
        NhanVien nv = new NhanVien();
        nv.setHoTen(hoTen);
        nv.setNgaySinh(LocalDate.of(1990, 1, 1));
        nv.setGioiTinh(GioiTinh.NAM);
        nv.setDiaChi("Đà Nẵng");
        nv.setSoDienThoai(sdt);
        nv.setEmail(email);
        nv.setChucVu(ChucVu.NHAN_VIEN);
        nv.setLaAdmin(laAdmin);
        entityManager.persist(nv);
        return nv;
    }

    private TaiKhoan taoTaiKhoan(String tenDangNhap, NhanVien nv, KhachHang kh) {
        TaiKhoan tk = new TaiKhoan();
        tk.setTenDangNhap(tenDangNhap);
        tk.setNhanVien(nv);
        tk.setKhachHang(kh);
        entityManager.persist(tk);
        return tk;
    }

    private KhachHang taoKhachHang(String maKh, String hoTen, String sdt, boolean laMua, boolean laBan) {
        KhachHang kh = new KhachHang();
        kh.setMaKh(maKh);
        kh.setHoTen(hoTen);
        kh.setSoDienThoai(sdt);
        kh.setLaKhMua(laMua);
        kh.setLaKhBan(laBan);
        kh.setTrangThaiDuyet(TrangThaiDuyet.DA_DUYET);
        entityManager.persist(kh);
        return kh;
    }

    private BatDongSan taoBds(String maBds, KhachHang kh, TinhTrangBds tinhTrang, LocalDate ngayDang) {
        BatDongSan bds = new BatDongSan();
        bds.setMaBds(maBds);
        bds.setKhachHang(kh);
        bds.setLoaiBds(LoaiBds.NHA_O);
        bds.setDiaChi("24 Nguyễn Hữu Thọ, Đà Nẵng");
        bds.setViTri(ViTri.TRUNG_TAM);
        bds.setHuong(Huong.DONG);
        bds.setDienTich(new BigDecimal("100.00"));
        bds.setGia(new BigDecimal("3000000000"));
        bds.setTinhTrang(tinhTrang);
        bds.setNgayDang(ngayDang);
        entityManager.persist(bds);
        return bds;
    }

    private void taoHinhAnh(BatDongSan bds, String duongDan, int thuTu) {
        HinhAnhBds anh = new HinhAnhBds();
        anh.setBatDongSan(bds);
        anh.setDuongDan(duongDan);
        anh.setThuTu(thuTu);
        entityManager.persist(anh);
    }

    private void taoGiaoDich(
            String maGd, NhanVien nv, KhachHang khMua, KhachHang khBan, BatDongSan bds, TinhTrangGiaoDich tinhTrang) {
        GiaoDich gd = new GiaoDich();
        gd.setMaGd(maGd);
        gd.setNhanVien(nv);
        gd.setKhMua(khMua);
        gd.setKhBan(khBan);
        gd.setBatDongSan(bds);
        gd.setSoTien(new BigDecimal("3000000000"));
        gd.setNgayGd(LocalDate.of(2026, 11, 25));
        gd.setTyLeHoaHong(new BigDecimal("2.00"));
        gd.setTinhTrang(tinhTrang);
        entityManager.persist(gd);
    }
}
