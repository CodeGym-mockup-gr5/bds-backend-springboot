package com.codegym.bds_backend.goiy;

import com.codegym.bds_backend.common.enums.ViTri;
import java.math.BigDecimal;

public record DuLieuBdsChamDiem(ViTri viTri, BigDecimal dienTich, BigDecimal gia) {
}
