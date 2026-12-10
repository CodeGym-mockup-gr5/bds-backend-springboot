package com.codegym.bds_backend.thongbao;

import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.html.HtmlNoiDungSanitizer;
import lombok.RequiredArgsConstructor;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ThongBaoHtmlSanitizer {
    public static final int SO_KY_TU_TOI_DA = 5000;
    private static final String TRUONG_NOI_DUNG = "noiDung";

    private final HtmlNoiDungSanitizer htmlNoiDungSanitizer;

    public String sanitizeNoiDung(String noiDung) {
        Element body = htmlNoiDungSanitizer.cleanBody(noiDung);
        String chuThuan = ThongBaoTomTat.extractChuThuan(body);
        if (chuThuan.isEmpty() && body.select("img").isEmpty()) {
            throw BadRequestException.fieldError(TRUONG_NOI_DUNG, "Xin mời nhập đầy đủ thông tin");
        }
        if (chuThuan.length() > SO_KY_TU_TOI_DA) {
            throw BadRequestException.fieldError(TRUONG_NOI_DUNG, "Nội dung thông báo tối đa 5000 ký tự");
        }
        return body.html();
    }
}
