package org.tinyquest.rag.util;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;

public final class HtmlTextExtractor {

    private HtmlTextExtractor() {
    }

    public static String extractFromXhtml(String xhtml) {
        if (xhtml == null || xhtml.isBlank()) {
            return "";
        }
        Document document = Jsoup.parse(xhtml, "", Parser.xmlParser());
        Element body = document.body();
        if (body == null) {
            return "";
        }
        String text = body.text();
        return text == null ? "" : text.trim();
    }
}
