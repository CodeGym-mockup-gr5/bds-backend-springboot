package com.codegym.bds_backend.thongbao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThongBaoTomTatTest {

    @Test
    void createTomTat_html_traVeChuThuan() {
        String tomTat = ThongBaoTomTat.createTomTat(
                "<h2>Lịch nghỉ</h2><p>Trung tâm <strong>nghỉ</strong> lễ.<br>Hẹn gặp lại</p>"
                        + "<img src=\"https://res.cloudinary.com/x/a.png\">");

        assertEquals("Lịch nghỉ Trung tâm nghỉ lễ. Hẹn gặp lại", tomTat);
    }

    @Test
    void createTomTat_chuThuanCoXuongDong_gopThanhMotDong() {
        assertEquals("Dòng 1 Dòng 2", ThongBaoTomTat.createTomTat("Dòng 1\nDòng 2\r\n"));
    }

    @Test
    void createTomTat_ngan_khongThemDauLuoc() {
        String noiDung = "a".repeat(200);

        assertEquals(noiDung, ThongBaoTomTat.createTomTat(noiDung));
    }

    @Test
    void createTomTat_dai_catTheoTuVaThemDauLuoc() {
        String noiDung = "<p>" + "thông báo ".repeat(40) + "</p>";

        String tomTat = ThongBaoTomTat.createTomTat(noiDung);

        assertTrue(tomTat.length() <= 200);
        assertTrue(tomTat.endsWith("báo…"));
        assertTrue(("thông báo ".repeat(40)).startsWith(tomTat.substring(0, tomTat.length() - 1)));
    }

    @Test
    void createTomTat_motTuRatDai_catCung() {
        String tomTat = ThongBaoTomTat.createTomTat("x".repeat(300));

        assertEquals("x".repeat(199) + "…", tomTat);
    }

    @Test
    void createTomTat_rong_traVeChuoiRong() {
        assertEquals("", ThongBaoTomTat.createTomTat(null));
        assertEquals("", ThongBaoTomTat.createTomTat("  "));
    }
}
