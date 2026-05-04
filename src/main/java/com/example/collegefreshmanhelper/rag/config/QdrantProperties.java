package com.example.collegefreshmanhelper.rag.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "rag.qdrant")
public class QdrantProperties {

    /**
     * 是否启用 Qdrant 在线检索。
     */
    private boolean enabled = true;

    /**
     * Qdrant 基础地址。
     */
    private String baseUrl = "http://127.0.0.1:6333";

    /**
     * API Key，可为空。
     */
    private String apiKey;

    /**
     * 默认集合名。
     */
    private String collectionName = "freshman_qa";

    /**
     * 默认召回条数。
     */
    private int searchLimit = 8;

    /**
     * 最低分阈值，低于该值视为未命中。
     */
    private double scoreThreshold = 0.55D;
}
