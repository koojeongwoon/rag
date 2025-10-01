package org.tinyquest.rag.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(TikaClientProperties.class)
public class TikaConfig {
}
