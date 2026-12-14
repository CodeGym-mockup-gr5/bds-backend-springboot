package com.codegym.bds_backend.hoithoai;

import com.codegym.bds_backend.hoithoai.dto.TinNhanResponse;
import java.util.List;

public record TinNhanMoiEvent(TinNhanResponse tinNhan, List<Long> taiKhoanNhanIds) {
}
