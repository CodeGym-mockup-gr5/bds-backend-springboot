package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.common.enums.ViTri;
import java.math.BigDecimal;

public record DuLieuNhuCauChamDiem(
        ViTri viTri, BigDecimal dienTichMin, BigDecimal dienTichMax, BigDecimal giaMin, BigDecimal giaMax) {

    public boolean coNganSach() {
        return giaMin != null && giaMax != null;
    }
}
