package com.codegym.bds_backend.bieumau;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TepBieuMauUtilTest {
    @Test
    void layTenTep_boHauToNgauNhienVaThamSoTruyVan() {
        String url = "https://res.cloudinary.com/demo/raw/upload/v1/bieu-mau/hop-dong-1a2b3c4d.docx?x=1";

        assertEquals("hop-dong.docx", TepBieuMauUtil.layTenTep(url));
    }

    @Test
    void layTenTep_giuNguyenTenKhongCoHauTo() {
        assertEquals("mau-don.docx", TepBieuMauUtil.layTenTep("/files/bieu-mau/mau-don.docx"));
    }

    @Test
    void layTenTep_rongKhiKhongCoDuongDan() {
        assertEquals("", TepBieuMauUtil.layTenTep(null));
        assertEquals("", TepBieuMauUtil.layTenTep(" "));
    }

    @Test
    void layLoaiTep_vietHoaTheoDuoiTep() {
        assertEquals("XLSX", TepBieuMauUtil.layLoaiTep("https://x/y/bang-gia.xlsx"));
        assertEquals("", TepBieuMauUtil.layLoaiTep("https://x/y/khongduoi"));
        assertEquals("", TepBieuMauUtil.layLoaiTep(null));
    }
}
