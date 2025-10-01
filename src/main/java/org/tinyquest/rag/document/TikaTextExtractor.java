package org.tinyquest.rag.document;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.tinyquest.rag.config.TikaClientProperties;
import org.tinyquest.rag.util.HtmlTextExtractor;
import org.tinyquest.rag.util.RmetaJsonExtractor;

import java.io.IOException;
import java.io.InputStream;

/**
 * Delegates binary document/text extraction to an external Apache Tika server.
 * <p>
 * The extractor attempts plain-text output first, then HTML, and finally the configured
 * recursive metadata endpoint (e.g. /rmeta/text) before failing.
 */
@Component
public class TikaTextExtractor {

    private static final String DEFAULT_TEXT_ENDPOINT = "/tika";

    private final RestClient restClient;
    private final String textEndpoint;
    private final String rmetaEndpoint;

    @Autowired
    public TikaTextExtractor(RestClient.Builder restClientBuilder, TikaClientProperties properties) {
        RestClient.Builder builder = restClientBuilder.baseUrl(properties.getBaseUrl());
        if (StringUtils.hasText(properties.getUsername())) {
            builder = builder.defaultHeaders(headers -> headers.setBasicAuth(properties.getUsername(), properties.getPassword()));
        }
        this.restClient = builder.build();
        this.textEndpoint = StringUtils.hasText(properties.getTextEndpoint())
                ? properties.getTextEndpoint()
                : DEFAULT_TEXT_ENDPOINT;
        this.rmetaEndpoint = properties.getRmetaEndpoint();
    }

    public String extractText(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }

        MediaType mediaType = resolveMediaType(file);

        String text = safeRequest(textEndpoint, mediaType, file, MediaType.TEXT_PLAIN);
        if (StringUtils.hasText(text)) {
            return text.trim();
        }

        String html = safeRequest(textEndpoint, mediaType, file, MediaType.TEXT_HTML);
        if (StringUtils.hasText(html)) {
            String extracted = HtmlTextExtractor.extractFromXhtml(html);
            if (StringUtils.hasText(extracted)) {
                return extracted;
            }
        }

        if (StringUtils.hasText(rmetaEndpoint)) {
            String json = safeRequest(rmetaEndpoint, mediaType, file, MediaType.APPLICATION_JSON);
            String rmetaText = RmetaJsonExtractor.extract(json);
            if (StringUtils.hasText(rmetaText)) {
                return rmetaText;
            }
        }

        throw new IllegalStateException("Tika server returned no textual content");
    }

    private String safeRequest(String endpoint, MediaType fileMediaType, MultipartFile file, MediaType accept) throws IOException {
        if (!StringUtils.hasText(endpoint)) {
            return null;
        }
        try (InputStream inputStream = file.getInputStream()) {
            InputStreamResource resource = new InputStreamResource(inputStream) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };

            return restClient.put()
                    .uri(endpoint)
                    .contentType(fileMediaType)
                    .accept(accept)
                    .body(resource)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException ex) {
            int status = ex.getRawStatusCode();
            if (status == 401 || status == 403 || status == 404) {
                throw new IOException("Tika request failed with status " + status, ex);
            }
            return null;
        } catch (RestClientException ex) {
            throw new IOException("Failed to call Tika server", ex);
        }
    }

    private MediaType resolveMediaType(MultipartFile file) {
        String contentType = file.getContentType();
        if (StringUtils.hasText(contentType)) {
            try {
                return MediaType.parseMediaType(contentType);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
