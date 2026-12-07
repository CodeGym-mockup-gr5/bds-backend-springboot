package com.codegym.bds_backend.thongbao;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

public final class ThongBaoTomTat {
    public static final int DO_DAI_TOI_DA = 200;
    private static final String DAU_LUOC = "…";

    private ThongBaoTomTat() {
    }

    public static String extractChuThuan(Element element) {
        return element.text().replace(' ', ' ').strip();
    }

    public static String createTomTat(String noiDung) {
        if (noiDung == null || noiDung.isBlank()) {
            return "";
        }
        String chuThuan = extractChuThuan(Jsoup.parseBodyFragment(noiDung).body());
        if (chuThuan.length() <= DO_DAI_TOI_DA) {
            return chuThuan;
        }
        int gioiHan = DO_DAI_TOI_DA - DAU_LUOC.length();
        String phanDau = chuThuan.substring(0, gioiHan);
        if (!Character.isWhitespace(chuThuan.charAt(gioiHan))) {
            int viTriKhoangTrang = phanDau.lastIndexOf(' ');
            if (viTriKhoangTrang > 0) {
                phanDau = phanDau.substring(0, viTriKhoangTrang);
            }
        }
        if (!phanDau.isEmpty() && Character.isHighSurrogate(phanDau.charAt(phanDau.length() - 1))) {
            phanDau = phanDau.substring(0, phanDau.length() - 1);
        }
        return phanDau.stripTrailing() + DAU_LUOC;
    }
}
