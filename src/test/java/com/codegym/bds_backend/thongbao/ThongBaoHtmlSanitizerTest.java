package com.codegym.bds_backend.thongbao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.html.HtmlNoiDungSanitizer;
import com.codegym.bds_backend.config.AppProperties;
import org.junit.jupiter.api.Test;

class ThongBaoHtmlSanitizerTest {
    private static final String ANH_HOP_LE = "https://res.cloudinary.com/bds-cloud/image/upload/v1/thong-bao/a.png";

    private final ThongBaoHtmlSanitizer sanitizer = new ThongBaoHtmlSanitizer(new HtmlNoiDungSanitizer(
            new AppProperties(null, null, null, new AppProperties.Cloudinary("bds-cloud", "key", "secret"), null)));

    @Test
    void sanitizeNoiDung_theChoPhep_giuNguyen() {
        String html = "<h2>Tiêu đề</h2><h3>Mục</h3><p>Xin <strong>chào</strong> <b>đậm</b> <em>nghiêng</em> "
                + "<i>i</i> <u>gạch</u> <s>xóa</s><br></p><ul><li>Một</li></ul><ol><li>Hai</li></ol>"
                + "<blockquote>Trích dẫn</blockquote>";

        assertEquals(html, sanitizer.sanitizeNoiDung(html));
    }

    @Test
    void sanitizeNoiDung_boScriptVaNoiDungScript() {
        String ketQua = sanitizer.sanitizeNoiDung("<p>An toàn</p><script>alert('x')</script>");

        assertEquals("<p>An toàn</p>", ketQua);
    }

    @Test
    void sanitizeNoiDung_boThuocTinhOnErrorStyleClass() {
        String ketQua = sanitizer.sanitizeNoiDung(
                "<p style=\"color:red\" class=\"x\" onclick=\"hack()\">Chữ</p>"
                        + "<img src=\"" + ANH_HOP_LE + "\" onerror=\"alert(1)\" style=\"width:1px\" alt=\"Ảnh\">");

        assertEquals("<p>Chữ</p><img src=\"" + ANH_HOP_LE + "\" alt=\"Ảnh\">", ketQua);
    }

    @Test
    void sanitizeNoiDung_theKhongChoPhep_boTheGiuChu() {
        String ketQua = sanitizer.sanitizeNoiDung("<div><span>Giữ chữ</span></div><h1>Tiêu đề lớn</h1>");

        assertEquals("Giữ chữTiêu đề lớn", ketQua);
    }

    @Test
    void sanitizeNoiDung_hrefJavascript_boLienKetGiuChu() {
        String ketQua = sanitizer.sanitizeNoiDung("<p><a href=\"javascript:alert(1)\">Bấm</a></p>");

        assertEquals("<p>Bấm</p>", ketQua);
    }

    @Test
    void sanitizeNoiDung_lienKetHopLe_ganRelVaTarget() {
        String ketQua = sanitizer.sanitizeNoiDung(
                "<p><a href=\"https://example.com\" target=\"_self\" rel=\"opener\">Web</a>"
                        + "<a href=\"mailto:a@b.vn\">Thư</a></p>");

        assertTrue(ketQua.contains("<a href=\"https://example.com\" rel=\"noopener noreferrer\" target=\"_blank\">"));
        assertTrue(ketQua.contains("<a href=\"mailto:a@b.vn\" rel=\"noopener noreferrer\" target=\"_blank\">"));
        assertFalse(ketQua.contains("_self"));
    }

    @Test
    void sanitizeNoiDung_anhNgoaiCloudinary_biBo() {
        String ketQua = sanitizer.sanitizeNoiDung("<p>Chữ</p>"
                + "<img src=\"https://evil.com/a.png\">"
                + "<img src=\"http://res.cloudinary.com/bds-cloud/a.png\">"
                + "<img src=\"https://res.cloudinary.com/cloud-khac/a.png\">"
                + "<img src=\"https://res.cloudinary.com/bds-cloud/../cloud-khac/a.png\">"
                + "<img src=\"data:image/png;base64,AAAA\">");

        assertEquals("<p>Chữ</p>", ketQua);
    }

    @Test
    void sanitizeNoiDung_chiCoAnhCloudinary_hopLe() {
        String ketQua = sanitizer.sanitizeNoiDung("<p><img src=\"" + ANH_HOP_LE + "\"></p>");

        assertEquals("<p><img src=\"" + ANH_HOP_LE + "\"></p>", ketQua);
    }

    @Test
    void sanitizeNoiDung_rongSauKhiLoc_nemLoiTheoTruongNoiDung() {
        BadRequestException loi = assertThrows(BadRequestException.class,
                () -> sanitizer.sanitizeNoiDung(
                        "<p>&nbsp;</p><script>alert(1)</script><img src=\"https://evil.com/a.png\">"));

        assertEquals("Xin mời nhập đầy đủ thông tin", loi.getMessage());
        assertEquals("noiDung", loi.getErrors().get(0).field());
    }

    @Test
    void sanitizeNoiDung_chuThuanVuot5000_nemLoi() {
        BadRequestException loi = assertThrows(BadRequestException.class,
                () -> sanitizer.sanitizeNoiDung("<p><strong>" + "a".repeat(5001) + "</strong></p>"));

        assertEquals("Nội dung thông báo tối đa 5000 ký tự", loi.getMessage());
        assertEquals("noiDung", loi.getErrors().get(0).field());
    }

    @Test
    void sanitizeNoiDung_chuThuanDung5000_hopLeDuHtmlDaiHon() {
        String html = "<p><strong>" + "a".repeat(5000) + "</strong></p>";

        assertEquals(html, sanitizer.sanitizeNoiDung(html));
    }

    @Test
    void sanitizeNoiDung_duLieuCuChuThuan_giuNguyen() {
        assertEquals("Dòng 1\nDòng 2", sanitizer.sanitizeNoiDung("Dòng 1\nDòng 2"));
    }
}
