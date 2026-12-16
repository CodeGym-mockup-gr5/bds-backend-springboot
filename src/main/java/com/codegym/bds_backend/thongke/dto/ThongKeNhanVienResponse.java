package com.codegym.bds_backend.thongke.dto;

import java.util.List;

public record ThongKeNhanVienResponse(int nam, Integer thang, List<ThongKeNhanVienItemResponse> items) {
}
