package com.codegym.bds_backend.hoithoai.dto;

public record TinNhanRealtimeMessage(String loai, Long hoiThoaiId, TinNhanResponse tinNhan) {
    public static final String LOAI_TIN_NHAN_MOI = "TIN_NHAN_MOI";

    public static TinNhanRealtimeMessage fromTinNhanMoi(TinNhanResponse tinNhan) {
        return new TinNhanRealtimeMessage(LOAI_TIN_NHAN_MOI, tinNhan.hoiThoaiId(), tinNhan);
    }
}
