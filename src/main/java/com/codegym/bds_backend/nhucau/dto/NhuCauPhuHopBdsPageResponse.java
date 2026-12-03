package com.codegym.bds_backend.nhucau.dto;

import com.codegym.bds_backend.common.response.PageResponse;

public record NhuCauPhuHopBdsPageResponse(
        BatDongSanNhuCauSummaryResponse batDongSan,
        PageResponse<NhuCauPhuHopBdsItemResponse> danhSachNhuCau) {
}
