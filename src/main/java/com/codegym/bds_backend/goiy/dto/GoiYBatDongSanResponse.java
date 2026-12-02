package com.codegym.bds_backend.goiy.dto;

import com.codegym.bds_backend.batdongsan.dto.BatDongSanListItemResponse;
import com.codegym.bds_backend.goiy.LyDoPhuHop;
import java.util.List;

public record GoiYBatDongSanResponse(BatDongSanListItemResponse batDongSan, int diemPhuHop, List<LyDoPhuHop> lyDo) {
}
