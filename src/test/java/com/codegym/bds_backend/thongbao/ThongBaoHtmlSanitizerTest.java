package com.codegym.bds_backend.thongbao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThongBaoHtmlSanitizerTest {

    @Test
    void sanitize_giuLaiTheDinhDangVaAnhAnToan() {
        String raw = "<h2>Tiêu đề</h2><p><strong>Đậm</strong> <em>Nghiêng</em></p>"
                + "<ul><li>Mục 1</li></ul>"
                + "<a href=\"https://example.com\" target=\"_blank\">Xem</a>"
                + "<img src=\"https://res.cloudinary.com/demo/image/upload/sample.jpg\" alt=\"Ảnh\">";

        String clean = ThongBaoHtmlSanitizer.sanitize(raw);

        assertTrue(clean.contains("<h2>Tiêu đề</h2>"));
        assertTrue(clean.contains("<strong>Đậm</strong>"));
        assertTrue(clean.contains("<ul><li>Mục 1</li></ul>"));
        assertTrue(clean.contains("href=\"https://example.com\""));
        assertTrue(clean.contains("rel=\"noopener noreferrer\""));
        assertTrue(clean.contains("<img src=\"https://res.cloudinary.com/demo/image/upload/sample.jpg\""));
    }

    @Test
    void sanitize_loaiBoScriptIframeVaThuocTinhDocHai() {
        String raw = "<p onclick=\"alert(1)\">Nội dung</p>"
                + "<script>alert('xss')</script>"
                + "<iframe src=\"https://evil.com\"></iframe>"
                + "<img src=\"javascript:alert(1)\" onerror=\"alert(2)\">"
                + "<img src=\"data:image/svg+xml,<svg></svg>\">"
                + "<a href=\"javascript:alert(3)\">Click</a>";

        String clean = ThongBaoHtmlSanitizer.sanitize(raw);

        assertFalse(clean.contains("<script"));
        assertFalse(clean.contains("<iframe"));
        assertFalse(clean.contains("onclick"));
        assertFalse(clean.contains("onerror"));
        assertFalse(clean.contains("javascript:"));
        assertFalse(clean.contains("data:image/svg+xml"));
        assertTrue(clean.contains("<p>Nội dung</p>"));
    }

    @Test
    void isEmptyContent_kiemTraDungCacTruongHopRongVaChiCoAnh() {
        assertTrue(ThongBaoHtmlSanitizer.isEmptyContent(null));
        assertTrue(ThongBaoHtmlSanitizer.isEmptyContent("<p><br></p>"));
        assertTrue(ThongBaoHtmlSanitizer.isEmptyContent("<p>&nbsp;   </p>"));
        assertTrue(ThongBaoHtmlSanitizer.isEmptyContent(
                ThongBaoHtmlSanitizer.sanitize("<script>alert(1)</script>")));
        assertFalse(ThongBaoHtmlSanitizer.isEmptyContent(
                "<p><img src=\"https://res.cloudinary.com/demo/a.jpg\"></p>"));
        assertFalse(ThongBaoHtmlSanitizer.isEmptyContent("<p>Có chữ</p>"));
    }

    @Test
    void toPlainTextExcerpt_chuyenHtmlSangChuThuanVaCatGon() {
        String html = "<p><strong>Thông báo</strong>   nghỉ lễ &amp; họp   <em>đầu tuần</em></p>"
                + "<img src=\"https://res.cloudinary.com/demo/a.jpg\">";
        assertEquals("Thông báo nghỉ lễ & họp đầu tuần",
                ThongBaoHtmlSanitizer.toPlainTextExcerpt(html, 200));

        String longHtml = "<p>" + "Nội dung thông báo rất dài ".repeat(15) + "</p>";
        String excerpt = ThongBaoHtmlSanitizer.toPlainTextExcerpt(longHtml, 200);
        assertTrue(excerpt.endsWith("..."));
        assertTrue(excerpt.length() <= 203);
    }
}
