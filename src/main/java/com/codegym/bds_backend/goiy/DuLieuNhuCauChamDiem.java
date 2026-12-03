package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.nhucau.NhuCau;
import java.math.BigDecimal;

public record DuLieuNhuCauChamDiem(
        ViTri viTri, BigDecimal dienTichMin, BigDecimal dienTichMax, BigDecimal giaMin, BigDecimal giaMax) {

    /** Scoring input of a demand, shared by every service that suggests matches. */
    public static DuLieuNhuCauChamDiem from(NhuCau nhuCau) {
        return new DuLieuNhuCauChamDiem(nhuCau.getViTri(), nhuCau.getDienTichMin(), nhuCau.getDienTichMax(),
                toBigDecimal(nhuCau.getGiaMin()), toBigDecimal(nhuCau.getGiaMax()));
    }

    public boolean coNganSach() {
        return giaMin != null && giaMax != null;
    }

    private static BigDecimal toBigDecimal(Long giaTri) {
        return giaTri == null ? null : BigDecimal.valueOf(giaTri);
    }
}
