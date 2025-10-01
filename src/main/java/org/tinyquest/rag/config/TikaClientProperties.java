package org.tinyquest.rag.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rag.tika")
public class TikaClientProperties {

    /**
     * Base URL of the Apache Tika server (e.g., http://localhost:9998).
     */
    private String baseUrl = "http://localhost:9998";

    /**
     * Endpoint for plain text extraction.
     */
    private String textEndpoint = "/tika";

    /**
     * Optional endpoint for recursive metadata extraction (e.g., /rmeta/text).
     */
    private String rmetaEndpoint;

    /**
     * Optional basic auth username.
     */
    private String username;

    /**
     * Optional basic auth password.
     */
    private String password;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getTextEndpoint() {
        return textEndpoint;
    }

    public void setTextEndpoint(String textEndpoint) {
        this.textEndpoint = textEndpoint;
    }

    public String getRmetaEndpoint() {
        return rmetaEndpoint;
    }

    public void setRmetaEndpoint(String rmetaEndpoint) {
        this.rmetaEndpoint = rmetaEndpoint;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
