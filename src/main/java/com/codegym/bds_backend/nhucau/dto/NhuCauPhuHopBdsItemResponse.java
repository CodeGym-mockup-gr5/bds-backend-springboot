package com.codegym.bds_backend.nhucau.dto;

import com.codegym.bds_backend.goiy.LyDoPhuHop;
import java.util.List;

public record NhuCauPhuHopBdsItemResponse(
        NhuCauResponse nhuCau,
        int diemPhuHop,
        List<LyDoPhuHop> lyDo) {
}
