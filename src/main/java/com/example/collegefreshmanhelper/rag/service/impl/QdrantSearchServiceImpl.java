package com.example.collegefreshmanhelper.rag.service.impl;

import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.rag.config.QdrantProperties;
import com.example.collegefreshmanhelper.rag.service.QdrantSearchService;
import com.example.collegefreshmanhelper.rag.vo.QdrantHitVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QdrantSearchServiceImpl implements QdrantSearchService {

    private final QdrantProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 根据配置判断 Qdrant 在线检索当前是否可用。
     */
    @Override
    public boolean isAvailable() {
        return properties.isEnabled() && StringUtils.hasText(properties.getBaseUrl());
    }

    /**
     * 调用 Qdrant 检索接口，返回带有 knowledge_id 和相似度的命中结果。
     */
    @Override
    public List<QdrantHitVO> search(List<Double> vector, String collectionName, int limit) {
        if (!isAvailable() || vector == null || vector.isEmpty()) {
            return List.of();
        }

        String targetCollection = StringUtils.hasText(collectionName) ? collectionName.trim() : properties.getCollectionName();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("vector", vector);
        payload.put("limit", Math.max(1, limit));
        payload.put("with_payload", true);

        JsonNode root = invoke("/collections/" + targetCollection + "/points/search", payload);
        JsonNode result = root.path("result");
        if (!result.isArray()) {
            throw new BusinessException("Qdrant 检索返回格式异常");
        }

        List<QdrantHitVO> hits = new ArrayList<>();
        for (JsonNode item : result) {
            JsonNode knowledgeIdNode = item.path("payload").path("knowledge_id");
            if (!knowledgeIdNode.canConvertToLong()) {
                continue;
            }
            QdrantHitVO hit = new QdrantHitVO();
            hit.setKnowledgeId(knowledgeIdNode.asLong());
            hit.setScore(item.path("score").asDouble());
            hits.add(hit);
        }
        return hits;
    }

    /**
     * 执行底层 Qdrant HTTP 请求并解析返回 JSON。
     */
    private JsonNode invoke(String path, Map<String, Object> payload) {
        try {
            RestClient.RequestBodySpec request = RestClient.builder()
                    .baseUrl(properties.getBaseUrl())
                    .build()
                    .post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON);
            if (StringUtils.hasText(properties.getApiKey())) {
                request.header("api-key", properties.getApiKey().trim());
            }
            String body = request
                    .body(payload)
                    .retrieve()
                    .body(String.class);
            return objectMapper.readTree(body);
        } catch (Exception exception) {
            throw new BusinessException("调用 Qdrant 检索失败: " + exception.getMessage());
        }
    }
}
