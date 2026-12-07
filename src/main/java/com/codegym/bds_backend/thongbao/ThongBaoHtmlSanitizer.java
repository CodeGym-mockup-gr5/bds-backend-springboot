package com.codegym.bds_backend.thongbao;

import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.config.AppProperties;
import java.net.URI;
import java.net.URISyntaxException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

@Component
public class ThongBaoHtmlSanitizer {
    public static final int SO_KY_TU_TOI_DA = 5000;
    private static final String TRUONG_NOI_DUNG = "noiDung";
    private static final String CLOUDINARY_HOST = "res.cloudinary.com";

    private final Safelist safelist;
    private final String cloudName;

    public ThongBaoHtmlSanitizer(AppProperties appProperties) {
        AppProperties.Cloudinary cloudinary = appProperties.cloudinary();
        String tenCloud = cloudinary == null ? null : cloudinary.cloudName();
        this.cloudName = tenCloud == null ? "" : tenCloud.strip();
        this.safelist = createSafelist();
    }

    public String sanitizeNoiDung(String noiDung) {
        Document daLoc = cleanHtml(noiDung == null ? "" : noiDung);
        Element body = daLoc.body();
        String chuThuan = ThongBaoTomTat.extractChuThuan(body);
        if (chuThuan.isEmpty() && body.select("img").isEmpty()) {
            throw BadRequestException.fieldError(TRUONG_NOI_DUNG, "Xin mời nhập đầy đủ thông tin");
        }
        if (chuThuan.length() > SO_KY_TU_TOI_DA) {
            throw BadRequestException.fieldError(TRUONG_NOI_DUNG, "Nội dung thông báo tối đa 5000 ký tự");
        }
        return body.html();
    }

    private Document cleanHtml(String html) {
        Document daLoc = new Cleaner(safelist).clean(Jsoup.parseBodyFragment(html, ""));
        daLoc.outputSettings().prettyPrint(false);
        for (Element img : daLoc.body().select("img")) {
            if (!isAnhCloudinary(img.attr("src"))) {
                img.remove();
            }
        }
        daLoc.body().select("a:not([href])").unwrap();
        return daLoc;
    }

    private boolean isAnhCloudinary(String src) {
        if (cloudName.isEmpty() || src == null || src.isBlank()) {
            return false;
        }
        try {
            URI uri = new URI(src.strip()).normalize();
            String path = uri.getPath();
            return "https".equalsIgnoreCase(uri.getScheme())
                    && CLOUDINARY_HOST.equalsIgnoreCase(uri.getHost())
                    && uri.getUserInfo() == null
                    && uri.getPort() == -1
                    && path != null
                    && path.startsWith("/" + cloudName + "/");
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static Safelist createSafelist() {
        return new Safelist()
                .addTags("p", "br", "strong", "b", "em", "i", "u", "s", "h2", "h3",
                        "ul", "ol", "li", "blockquote", "a", "img")
                .addAttributes("a", "href")
                .addAttributes("img", "src", "alt")
                .addProtocols("a", "href", "http", "https", "mailto")
                .addProtocols("img", "src", "https")
                .addEnforcedAttribute("a", "rel", "noopener noreferrer")
                .addEnforcedAttribute("a", "target", "_blank");
    }
}
