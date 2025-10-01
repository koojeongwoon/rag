package org.tinyquest.rag.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

public final class RmetaJsonExtractor {

    private static final ObjectMapper mapper = new ObjectMapper();
    private static final TypeReference<List<Map<String, Object>>> LIST_TYPE = new TypeReference<>() {
    };

    private RmetaJsonExtractor() {
    }

    public static String extract(String json) {
        if (!StringUtils.hasText(json)) {
            return "";
        }
        try {
            List<Map<String, Object>> payload = mapper.readValue(json, LIST_TYPE);
            for (Map<String, Object> entry : payload) {
                Object content = entry.get("X-TIKA:content");
                if (content instanceof String str && StringUtils.hasText(str)) {
                    return str.trim();
                }
            }
        } catch (JsonProcessingException ignored) {
        }
        return "";
    }
}
