package com.codegym.bds_backend.thongbao;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;

public final class ThongBaoHtmlSanitizer {

    public static final int WIDGET_EXCERPT_MAX_LENGTH = 200;

    private static final Safelist SAFELIST = buildSafelist();
    private static final Document.OutputSettings OUTPUT_SETTINGS =
            new Document.OutputSettings().prettyPrint(false);

    private ThongBaoHtmlSanitizer() {
    }

    private static Safelist buildSafelist() {
        return new Safelist()
                .addTags(
                        "p", "br", "h1", "h2", "h3", "h4",
                        "strong", "b", "em", "i", "u", "s", "del",
                        "blockquote", "hr", "ul", "ol", "li",
                        "a", "img", "span", "div", "code", "pre",
                        "table", "thead", "tbody", "tr", "th", "td")
                .addAttributes("a", "href", "title", "target")
                .addAttributes("img", "src", "alt", "title", "width", "height")
                .addAttributes("th", "colspan", "rowspan")
                .addAttributes("td", "colspan", "rowspan")
                .addProtocols("a", "href", "http", "https", "mailto")
                .addProtocols("img", "src", "http", "https")
                .addEnforcedAttribute("a", "rel", "noopener noreferrer");
    }

    public static String sanitize(String rawHtml) {
        if (rawHtml == null) {
            return "";
        }
        return Jsoup.clean(rawHtml, "", SAFELIST, OUTPUT_SETTINGS).trim();
    }

    public static boolean isEmptyContent(String sanitizedHtml) {
        if (sanitizedHtml == null || sanitizedHtml.isBlank()) {
            return true;
        }
        Document doc = Jsoup.parseBodyFragment(sanitizedHtml);
        boolean hasText = !doc.text().replace('\u00A0', ' ').trim().isEmpty();
        boolean hasImage = !doc.select("img[src]").isEmpty();
        return !hasText && !hasImage;
    }

    public static String toPlainTextExcerpt(String html, int maxLength) {
        if (html == null || html.isBlank() || maxLength <= 0) {
            return "";
        }
        String plain = Jsoup.parseBodyFragment(html)
                .text()
                .replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
        if (plain.length() <= maxLength) {
            return plain;
        }
        String truncated = plain.substring(0, maxLength);
        int lastSpace = truncated.lastIndexOf(' ');
        if (lastSpace > maxLength / 2) {
            truncated = truncated.substring(0, lastSpace);
        }
        truncated = truncated.replaceAll("[\\s.,;:!?-]+$", "");
        if (truncated.isEmpty()) {
            truncated = plain.substring(0, maxLength).trim();
        }
        return truncated + "...";
    }
}
