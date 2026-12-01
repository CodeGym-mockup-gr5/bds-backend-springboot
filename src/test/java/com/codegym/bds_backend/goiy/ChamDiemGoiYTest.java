package com.codegym.bds_backend.goiy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.common.enums.ViTri;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ChamDiemGoiYTest {
    private static final DuLieuNhuCauChamDiem NHU_CAU = new DuLieuNhuCauChamDiem(ViTri.NGOAI_O,
            new BigDecimal("80"), new BigDecimal("100"), new BigDecimal("3000000000"), new BigDecimal("4000000000"));
    private static final DuLieuNhuCauChamDiem NHU_CAU_KHONG_GIA = new DuLieuNhuCauChamDiem(ViTri.NGOAI_O,
            new BigDecimal("80"), new BigDecimal("100"), null, null);

    private static DuLieuBdsChamDiem bds(String dienTich, String gia) {
        return bds(ViTri.NGOAI_O, dienTich, gia);
    }

    private static DuLieuBdsChamDiem bds(ViTri viTri, String dienTich, String gia) {
        return new DuLieuBdsChamDiem(viTri, new BigDecimal(dienTich), new BigDecimal(gia));
    }

    private static KetQuaChamDiem chamDuoc(DuLieuNhuCauChamDiem nhuCau, DuLieuBdsChamDiem bds) {
        Optional<KetQuaChamDiem> ketQua = ChamDiemGoiY.scoreBatDongSan(nhuCau, bds);
        assertTrue(ketQua.isPresent());
        return ketQua.get();
    }

    private static void assertBiLoai(DuLieuNhuCauChamDiem nhuCau, DuLieuBdsChamDiem bds) {
        assertTrue(ChamDiemGoiY.scoreBatDongSan(nhuCau, bds).isEmpty());
    }

    private static LyDoPhuHop lyDo(KetQuaChamDiem ketQua, TieuChiGoiY tieuChi) {
        return ketQua.lyDo().stream().filter(item -> item.tieuChi() == tieuChi).findFirst().orElseThrow();
    }

    @Test
    void shouldCho100DiemWhenMoiTieuChiDeuKhop() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("90", "3500000000"));

        assertEquals(100, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.GIA, 40, 40, "Giá nằm trong ngân sách"),
                lyDo(ketQua, TieuChiGoiY.GIA));
        assertEquals(new LyDoPhuHop(TieuChiGoiY.DIEN_TICH, 35, 35, "Diện tích nằm trong khoảng"),
                lyDo(ketQua, TieuChiGoiY.DIEN_TICH));
        assertEquals(new LyDoPhuHop(TieuChiGoiY.VI_TRI, 25, 25, "Cùng vị trí"), lyDo(ketQua, TieuChiGoiY.VI_TRI));
    }

    @Test
    void shouldTru1DiemWhenGiaReHon5PhanTram() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("90", "2850000000"));

        assertEquals(99, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.GIA, 39, 40, "Giá thấp hơn ngân sách 5%"),
                lyDo(ketQua, TieuChiGoiY.GIA));
    }

    @Test
    void shouldTru4DiemWhenGiaReHon20PhanTram() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("90", "2400000000"));

        assertEquals(96, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.GIA, 36, 40, "Giá thấp hơn ngân sách 20%"),
                lyDo(ketQua, TieuChiGoiY.GIA));
    }

    @Test
    void shouldChamSan30DiemWhenGiaReHon60PhanTram() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("90", "1200000000"));

        assertEquals(90, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.GIA, 30, 40, "Giá thấp hơn ngân sách 60%"),
                lyDo(ketQua, TieuChiGoiY.GIA));
    }

    @Test
    void shouldGhiToiThieu1PhanTramWhenGiaLechRatIt() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("90", "2997000000"));

        assertEquals(new LyDoPhuHop(TieuChiGoiY.GIA, 40, 40, "Giá thấp hơn ngân sách 1%"),
                lyDo(ketQua, TieuChiGoiY.GIA));
    }

    @Test
    void shouldCho20DiemGiaWhenDatHon7Phay5PhanTram() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("90", "4300000000"));

        assertEquals(80, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.GIA, 20, 40, "Giá cao hơn ngân sách 8%"),
                lyDo(ketQua, TieuChiGoiY.GIA));
    }

    @Test
    void shouldCho0DiemGiaNhungKhongLoaiWhenDatHonDung15PhanTram() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("90", "4600000000"));

        assertEquals(60, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.GIA, 0, 40, "Giá cao hơn ngân sách 15%"),
                lyDo(ketQua, TieuChiGoiY.GIA));
    }

    @Test
    void shouldLoaiWhenDatHon15Phay1PhanTram() {
        assertBiLoai(NHU_CAU, bds("90", "4604000000"));
    }

    @Test
    void shouldGiamDiemDienTichWhenLonHon10PhanTram() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("110", "3500000000"));

        assertEquals(83, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.DIEN_TICH, 18, 35, "Diện tích lớn hơn mong muốn 10%"),
                lyDo(ketQua, TieuChiGoiY.DIEN_TICH));
    }

    @Test
    void shouldGiamDiemDienTichWhenNhoHon10PhanTram() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("72", "3500000000"));

        assertEquals(83, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.DIEN_TICH, 18, 35, "Diện tích nhỏ hơn mong muốn 10%"),
                lyDo(ketQua, TieuChiGoiY.DIEN_TICH));
    }

    @Test
    void shouldLoaiWhenDienTichLech20Phay1PhanTram() {
        assertBiLoai(NHU_CAU, bds("120.1", "3500000000"));
        assertBiLoai(NHU_CAU, bds("63.92", "3500000000"));
    }

    @Test
    void shouldCho0DiemViTriNhungKhongLoaiWhenKhacViTri() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds(ViTri.TRUNG_TAM, "90", "3500000000"));

        assertEquals(75, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.VI_TRI, 0, 25, "Khác vị trí"), lyDo(ketQua, TieuChiGoiY.VI_TRI));
    }

    @Test
    void shouldCho30DiemGiaWhenNhuCauKhongCoGia() {
        KetQuaChamDiem khopHet = chamDuoc(NHU_CAU_KHONG_GIA, bds("90", "9000000000"));
        KetQuaChamDiem lechDienTich = chamDuoc(NHU_CAU_KHONG_GIA, bds("110", "9000000000"));

        assertEquals(90, khopHet.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.GIA, 30, 40, "Chưa có ngân sách, tính mức trung bình"),
                lyDo(khopHet, TieuChiGoiY.GIA));
        assertEquals(73, lechDienTich.diemPhuHop());
    }

    @Test
    void shouldGiu65DiemWhenNhuCauKhongGiaKhacViTriDienTichTrongKhoang() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU_KHONG_GIA, bds(ViTri.TRUNG_TAM, "90", "9000000000"));

        assertEquals(65, ketQua.diemPhuHop());
        assertEquals(new LyDoPhuHop(TieuChiGoiY.VI_TRI, 0, 25, "Khác vị trí"), lyDo(ketQua, TieuChiGoiY.VI_TRI));
    }

    @Test
    void shouldLamTronTungTieuChiTruocKhiCongTong() {
        KetQuaChamDiem ketQua = chamDuoc(NHU_CAU, bds("72", "4050000000"));

        assertEquals(37, lyDo(ketQua, TieuChiGoiY.GIA).diem());
        assertEquals(18, lyDo(ketQua, TieuChiGoiY.DIEN_TICH).diem());
        assertEquals(80, ketQua.diemPhuHop());
    }

    @ParameterizedTest
    @CsvSource({
        "90, 3500000000", "72, 4050000000", "110, 4300000000", "100.6, 2850000000",
        "85, 4490000000", "64.5, 1200000000", "117.3, 3999999999", "99.99, 4555555555"
    })
    void shouldTongDiemLuonBangTongDiemCacLyDo(String dienTich, String gia) {
        for (DuLieuNhuCauChamDiem nhuCau : List.of(NHU_CAU, NHU_CAU_KHONG_GIA)) {
            for (ViTri viTri : ViTri.values()) {
                ChamDiemGoiY.scoreBatDongSan(nhuCau, bds(viTri, dienTich, gia)).ifPresent(ketQua -> assertEquals(
                        ketQua.lyDo().stream().mapToInt(LyDoPhuHop::diem).sum(), ketQua.diemPhuHop()));
            }
        }
    }

    @Test
    void shouldLoaiWhenGiaBang0() {
        assertBiLoai(NHU_CAU, bds("90", "0"));
        assertBiLoai(NHU_CAU_KHONG_GIA, bds("90", "0"));
    }

    @Test
    void shouldLoaiWhenTongDiem59() {
        assertBiLoai(NHU_CAU, bds("100.6", "4600000000"));
    }

    @Test
    void shouldGiuWhenTongDiem60() {
        assertEquals(ChamDiemGoiY.DIEM_TOI_THIEU, chamDuoc(NHU_CAU, bds("100", "4600000000")).diemPhuHop());
    }
}
