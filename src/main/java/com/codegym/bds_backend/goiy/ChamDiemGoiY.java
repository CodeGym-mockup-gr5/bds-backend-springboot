package com.codegym.bds_backend.goiy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

public final class ChamDiemGoiY {
    public static final int DIEM_TOI_THIEU = 60;

    private static final int SCALE = 10;
    private static final BigDecimal TRAM = BigDecimal.valueOf(100);
    private static final BigDecimal DIEM_GIA = BigDecimal.valueOf(40);
    private static final BigDecimal DIEM_DIEN_TICH = BigDecimal.valueOf(35);
    private static final BigDecimal DIEM_VI_TRI = BigDecimal.valueOf(25);
    private static final BigDecimal DIEM_GIA_KHONG_NGAN_SACH = BigDecimal.valueOf(30);
    private static final BigDecimal SAN_DIEM_GIA_THAP = BigDecimal.valueOf(30);
    private static final BigDecimal PHAN_TRAM_MOI_BUOC_GIA_THAP = BigDecimal.valueOf(5);
    private static final BigDecimal NGUONG_GIA_CAO = new BigDecimal("0.15");
    private static final BigDecimal NGUONG_DIEN_TICH = new BigDecimal("0.20");

    private ChamDiemGoiY() {
    }

    public static Optional<KetQuaChamDiem> scoreBatDongSan(DuLieuNhuCauChamDiem nhuCau, DuLieuBdsChamDiem bds) {
        if (bds.gia() == null || bds.gia().signum() <= 0) {
            return Optional.empty();
        }
        Optional<DiemTieuChi> gia = nhuCau.coNganSach()
                ? scoreGia(nhuCau, bds)
                : Optional.of(new DiemTieuChi(DIEM_GIA_KHONG_NGAN_SACH, TieuChiGoiY.GIA, DIEM_GIA.intValue(),
                        "Chưa có ngân sách, tính mức trung bình"));
        Optional<DiemTieuChi> dienTich = scoreDienTich(nhuCau, bds);
        if (gia.isEmpty() || dienTich.isEmpty()) {
            return Optional.empty();
        }
        List<LyDoPhuHop> lyDo = List.of(gia.get().toLyDo(), dienTich.get().toLyDo(), scoreViTri(nhuCau, bds).toLyDo());
        int diemPhuHop = lyDo.stream().mapToInt(LyDoPhuHop::diem).sum();
        if (diemPhuHop < DIEM_TOI_THIEU) {
            return Optional.empty();
        }
        return Optional.of(new KetQuaChamDiem(diemPhuHop, lyDo));
    }

    private static Optional<DiemTieuChi> scoreGia(DuLieuNhuCauChamDiem nhuCau, DuLieuBdsChamDiem bds) {
        BigDecimal gia = bds.gia();
        if (gia.compareTo(nhuCau.giaMin()) < 0) {
            BigDecimal lech = tinhDoLech(nhuCau.giaMin().subtract(gia), nhuCau.giaMin());
            BigDecimal soBuocTru = lech.multiply(TRAM)
                    .divide(PHAN_TRAM_MOI_BUOC_GIA_THAP, 0, RoundingMode.FLOOR);
            BigDecimal diem = DIEM_GIA.subtract(soBuocTru).max(SAN_DIEM_GIA_THAP);
            return Optional.of(new DiemTieuChi(diem, TieuChiGoiY.GIA, DIEM_GIA.intValue(),
                    "Giá thấp hơn ngân sách " + phanTram(lech) + "%"));
        }
        if (gia.compareTo(nhuCau.giaMax()) > 0) {
            BigDecimal lech = tinhDoLech(gia.subtract(nhuCau.giaMax()), nhuCau.giaMax());
            if (lech.compareTo(NGUONG_GIA_CAO) > 0) {
                return Optional.empty();
            }
            return Optional.of(new DiemTieuChi(giamTuyenTinh(DIEM_GIA, lech, NGUONG_GIA_CAO), TieuChiGoiY.GIA,
                    DIEM_GIA.intValue(), "Giá cao hơn ngân sách " + phanTram(lech) + "%"));
        }
        return Optional.of(new DiemTieuChi(DIEM_GIA, TieuChiGoiY.GIA, DIEM_GIA.intValue(),
                "Giá nằm trong ngân sách"));
    }

    private static Optional<DiemTieuChi> scoreDienTich(DuLieuNhuCauChamDiem nhuCau, DuLieuBdsChamDiem bds) {
        BigDecimal dienTich = bds.dienTich();
        BigDecimal lech;
        String moTa;
        if (dienTich.compareTo(nhuCau.dienTichMin()) < 0) {
            lech = tinhDoLech(nhuCau.dienTichMin().subtract(dienTich), nhuCau.dienTichMin());
            moTa = "Diện tích nhỏ hơn mong muốn ";
        } else if (dienTich.compareTo(nhuCau.dienTichMax()) > 0) {
            lech = tinhDoLech(dienTich.subtract(nhuCau.dienTichMax()), nhuCau.dienTichMax());
            moTa = "Diện tích lớn hơn mong muốn ";
        } else {
            return Optional.of(new DiemTieuChi(DIEM_DIEN_TICH, TieuChiGoiY.DIEN_TICH, DIEM_DIEN_TICH.intValue(),
                    "Diện tích nằm trong khoảng"));
        }
        if (lech.compareTo(NGUONG_DIEN_TICH) > 0) {
            return Optional.empty();
        }
        return Optional.of(new DiemTieuChi(giamTuyenTinh(DIEM_DIEN_TICH, lech, NGUONG_DIEN_TICH),
                TieuChiGoiY.DIEN_TICH, DIEM_DIEN_TICH.intValue(), moTa + phanTram(lech) + "%"));
    }

    private static DiemTieuChi scoreViTri(DuLieuNhuCauChamDiem nhuCau, DuLieuBdsChamDiem bds) {
        if (nhuCau.viTri() == bds.viTri()) {
            return new DiemTieuChi(DIEM_VI_TRI, TieuChiGoiY.VI_TRI, DIEM_VI_TRI.intValue(), "Cùng vị trí");
        }
        return new DiemTieuChi(BigDecimal.ZERO, TieuChiGoiY.VI_TRI, DIEM_VI_TRI.intValue(), "Khác vị trí");
    }

    private static BigDecimal tinhDoLech(BigDecimal chenhLech, BigDecimal moc) {
        return chenhLech.divide(moc, SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal giamTuyenTinh(BigDecimal diemToiDa, BigDecimal lech, BigDecimal nguong) {
        BigDecimal tiLeConLai = BigDecimal.ONE.subtract(lech.divide(nguong, SCALE, RoundingMode.HALF_UP));
        return diemToiDa.multiply(tiLeConLai);
    }

    private static int phanTram(BigDecimal lech) {
        return Math.max(1, lamTron(lech.multiply(TRAM)));
    }

    private static int lamTron(BigDecimal giaTri) {
        return giaTri.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    private record DiemTieuChi(BigDecimal diem, TieuChiGoiY tieuChi, int diemToiDa, String moTa) {
        LyDoPhuHop toLyDo() {
            return new LyDoPhuHop(tieuChi, lamTron(diem), diemToiDa, moTa);
        }
    }
}
