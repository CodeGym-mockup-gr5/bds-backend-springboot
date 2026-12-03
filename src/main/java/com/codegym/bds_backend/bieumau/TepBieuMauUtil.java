package com.codegym.bds_backend.bieumau;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class TepBieuMauUtil {
    public static final Set<String> DUOI_TEP_HOP_LE = Set.of("pdf", "doc", "docx", "xls", "xlsx");

    private static final Pattern HAU_TO_NGAU_NHIEN = Pattern.compile("-[0-9a-f]{8}(?=\\.[^.]+$)");

    private TepBieuMauUtil() {
    }

    public static String layDuoiTep(String tenHoacDuongDan) {
        if (tenHoacDuongDan == null) {
            return "";
        }
        int viTriCham = tenHoacDuongDan.lastIndexOf('.');
        if (viTriCham < 0 || viTriCham == tenHoacDuongDan.length() - 1) {
            return "";
        }
        return tenHoacDuongDan.substring(viTriCham + 1).toLowerCase(Locale.ROOT);
    }

    public static String layLoaiTep(String duongDanTep) {
        return layDuoiTep(duongDanTep).toUpperCase(Locale.ROOT);
    }

    public static String layTenTep(String duongDanTep) {
        if (duongDanTep == null || duongDanTep.isBlank()) {
            return "";
        }
        String duongDan = duongDanTep;
        int viTriHoi = duongDan.indexOf('?');
        if (viTriHoi >= 0) {
            duongDan = duongDan.substring(0, viTriHoi);
        }
        String tenTep = duongDan.substring(duongDan.lastIndexOf('/') + 1);
        return HAU_TO_NGAU_NHIEN.matcher(tenTep).replaceFirst("");
    }
}
