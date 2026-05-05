package com.example.collegefreshmanhelper.rag.service.impl;

import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.rag.config.BailianProperties;
import com.example.collegefreshmanhelper.rag.service.BailianLlmService;
import com.example.collegefreshmanhelper.rag.vo.KnowledgeDraftVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class BailianLlmServiceImpl implements BailianLlmService {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final BailianProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 根据配置和 API Key 判断 LLM 当前是否可用。
     */
    @Override
    public boolean isAvailable() {
        return properties.isEnabled()
                && properties.isLlmEnabled()
                && StringUtils.hasText(properties.getApiKey());
    }

    /**
     * 在有知识来源的前提下，向百炼请求流式回答，并把增量内容持续推给上层。
     */
    @Override
    public String streamAnswerFromSources(String question, List<String> sources, Consumer<String> chunkConsumer) {
        if (!isAvailable() || !StringUtils.hasText(question) || sources == null || sources.isEmpty()) {
            return null;
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getBaseUrl() + "/chat/completions"))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .header("Authorization", "Bearer " + properties.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(buildPayload(question, sources, true)),
                            StandardCharsets.UTF_8
                    ))
                    .build();

            HttpResponse<java.io.InputStream> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errorBody = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                throw new BusinessException("调用百炼 LLM 失败: HTTP " + response.statusCode() + " " + errorBody);
            }

            StringBuilder builder = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (!trimmed.startsWith("data:")) {
                        continue;
                    }
                    String data = trimmed.substring(5).trim();
                    if (!StringUtils.hasText(data)) {
                        continue;
                    }
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    String content = extractDeltaContent(objectMapper.readTree(data));
                    if (!StringUtils.hasText(content)) {
                        continue;
                    }
                    builder.append(content);
                    if (chunkConsumer != null) {
                        chunkConsumer.accept(content);
                    }
                }
            }

            String answer = builder.toString().trim();
            return StringUtils.hasText(answer) ? answer : null;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("调用百炼 LLM 失败: " + exception.getMessage());
        }
    }

    /**
     * 在没有知识命中时，向百炼请求流式谨慎回答。
     */
    @Override
    public String streamAnswerWithoutSources(String question, Consumer<String> chunkConsumer) {
        if (!isAvailable() || !StringUtils.hasText(question)) {
            return null;
        }
        return streamCompletion(buildNoSourcePayload(question, true), chunkConsumer);
    }

    /**
     * 使用百炼将论坛内容提炼成结构化知识草稿。
     */
    @Override
    public KnowledgeDraftVO generateKnowledgeDraft(String sourceTypeLabel, String title, String content) {
        if (!isAvailable() || !StringUtils.hasText(content)) {
            return null;
        }
        Map<String, Object> payload = buildKnowledgeDraftPayload(sourceTypeLabel, title, content);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getBaseUrl() + "/chat/completions"))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .header("Authorization", "Bearer " + properties.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(payload),
                            StandardCharsets.UTF_8
                    ))
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException("调用百炼 LLM 失败: HTTP " + response.statusCode() + " " + response.body());
            }
            JsonNode root = objectMapper.readTree(response.body());
            String contentText = extractMessageContent(root);
            if (!StringUtils.hasText(contentText)) {
                return null;
            }
            JsonNode draftNode = objectMapper.readTree(contentText);
            KnowledgeDraftVO draft = new KnowledgeDraftVO();
            draft.setQuestionText(readNullableText(draftNode, "questionText"));
            draft.setAnswerText(readNullableText(draftNode, "answerText"));
            draft.setCategory(readNullableText(draftNode, "category"));
            draft.setContextText(readNullableText(draftNode, "contextText"));
            return draft;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("调用百炼 LLM 失败: " + exception.getMessage());
        }
    }

    /**
     * 将用户问题和知识片段拼装成给大模型使用的 Prompt。
     */
    private String buildPrompt(String question, List<String> sources) {
        StringBuilder builder = new StringBuilder();
        builder.append("用户问题：").append(question.trim()).append("\n\n");
        builder.append("知识片段：\n");
        int index = 1;
        for (String source : sources) {
            builder.append(index).append(". ").append(source).append("\n");
            index += 1;
        }
        builder.append("\n请根据以上知识片段回答。如果片段不足以支持明确结论，明确说出知识不足。");
        return builder.toString();
    }

    /**
     * 构造“有知识来源”场景下的聊天请求体。
     */
    private Map<String, Object> buildPayload(String question, List<String> sources, boolean stream) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", properties.getLlmModel());
        payload.put("temperature", properties.getTemperature());
        payload.put("stream", stream);
        payload.put("messages", List.of(
                Map.of(
                        "role", "system",
                        "content", "你是河北工程大学新生入学帮助助手。请依据提供的知识片段回答，不要编造未出现的事实。若知识不足，请一定明确加黑说明知识不足，且不要输出太多你自己查找到的内容。语气不要太严肃。"
                ),
                Map.of(
                        "role", "user",
                        "content", buildPrompt(question, sources)
                )
        ));
        return payload;
    }

    /**
     * 构造“无知识命中”场景下的聊天请求体。
     */
    private Map<String, Object> buildNoSourcePayload(String question, boolean stream) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", properties.getLlmModel());
        payload.put("temperature", properties.getTemperature());
        payload.put("stream", stream);
        payload.put("messages", List.of(
                Map.of(
                        "role", "system",
                        "content", "你是河北工程大学新生入学帮助助手。当前知识库没有直接命中用户问题。请不要假装引用知识库，也不要编造学校的具体事实。你可以基于常识给出谨慎、实用、自然的建议，并明确告诉用户这不是知识库命中的确定答案，建议他补充更具体场景或去论坛继续咨询。请使用简洁中文。"
                ),
                Map.of(
                        "role", "user",
                        "content", "用户问题：" + question.trim()
                )
        ));
        return payload;
    }

    /**
     * 构造知识草稿提炼请求体，要求大模型严格输出 JSON。
     */
    private Map<String, Object> buildKnowledgeDraftPayload(String sourceTypeLabel, String title, String content) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", properties.getLlmModel());
        payload.put("temperature", 0.2D);
        payload.put("stream", false);
        payload.put("messages", List.of(
                Map.of(
                        "role", "system",
                        "content", "你是高校论坛知识提炼助手。请把原始论坛内容整理为可审核的知识草稿，只能基于原文，不要编造。必须返回严格 JSON，字段固定为 questionText、answerText、category、contextText。category 可为空字符串。不要输出 markdown，不要输出解释。"
                ),
                Map.of(
                        "role", "user",
                        "content", buildKnowledgeDraftPrompt(sourceTypeLabel, title, content)
                )
        ));
        return payload;
    }

    /**
     * 拼装知识提炼提示词，保留来源类型和标题上下文。
     */
    private String buildKnowledgeDraftPrompt(String sourceTypeLabel, String title, String content) {
        StringBuilder builder = new StringBuilder();
        builder.append("来源类型：").append(StringUtils.hasText(sourceTypeLabel) ? sourceTypeLabel : "论坛内容").append("\n");
        if (StringUtils.hasText(title)) {
            builder.append("标题：").append(title.trim()).append("\n");
        }
        builder.append("原始内容：\n").append(content.trim()).append("\n\n");
        builder.append("要求：\n");
        builder.append("1. questionText 用用户真实会问的问题表述。\n");
        builder.append("2. answerText 直接给出可复用回答。\n");
        builder.append("3. contextText 补充适用条件、限制和上下文。\n");
        builder.append("4. 如果不适合入知识库，也尽量输出一个谨慎草稿，不要返回空。\n");
        builder.append("5. 只返回 JSON。");
        return builder.toString();
    }

    /**
     * 复用统一的流式 HTTP 调用逻辑，按数据帧拼接并输出增量内容。
     */
    private String streamCompletion(Map<String, Object> payload, Consumer<String> chunkConsumer) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(properties.getBaseUrl() + "/chat/completions"))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .header("Authorization", "Bearer " + properties.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(payload),
                            StandardCharsets.UTF_8
                    ))
                    .build();

            HttpResponse<java.io.InputStream> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errorBody = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                throw new BusinessException("调用百炼 LLM 失败: HTTP " + response.statusCode() + " " + errorBody);
            }

            StringBuilder builder = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (!trimmed.startsWith("data:")) {
                        continue;
                    }
                    String data = trimmed.substring(5).trim();
                    if (!StringUtils.hasText(data)) {
                        continue;
                    }
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    String content = extractDeltaContent(objectMapper.readTree(data));
                    if (!StringUtils.hasText(content)) {
                        continue;
                    }
                    builder.append(content);
                    if (chunkConsumer != null) {
                        chunkConsumer.accept(content);
                    }
                }
            }

            String answer = builder.toString().trim();
            return StringUtils.hasText(answer) ? answer : null;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException("调用百炼 LLM 失败: " + exception.getMessage());
        }
    }

    /**
     * 从非流式聊天返回中提取 message.content 文本。
     */
    private String extractMessageContent(JsonNode root) {
        JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
        if (contentNode.isTextual()) {
            return contentNode.asText();
        }
        if (contentNode.isArray()) {
            StringBuilder builder = new StringBuilder();
            for (JsonNode item : contentNode) {
                if (item.isTextual()) {
                    builder.append(item.asText());
                    continue;
                }
                JsonNode textNode = item.path("text");
                if (textNode.isTextual()) {
                    builder.append(textNode.asText());
                }
            }
            return builder.toString();
        }
        return null;
    }

    /**
     * 从百炼流式返回帧中提取本次新增的文本内容。
     */
    private String extractDeltaContent(JsonNode root) {
        JsonNode deltaNode = root.path("choices").path(0).path("delta").path("content");
        if (deltaNode.isTextual()) {
            return deltaNode.asText();
        }
        if (deltaNode.isArray()) {
            StringBuilder builder = new StringBuilder();
            for (JsonNode item : deltaNode) {
                if (item.isTextual()) {
                    builder.append(item.asText());
                    continue;
                }
                JsonNode textNode = item.path("text");
                if (textNode.isTextual()) {
                    builder.append(textNode.asText());
                }
            }
            return builder.toString();
        }
        return null;
    }

    /**
     * 从 JSON 节点中安全读取字符串字段。
     */
    private String readNullableText(JsonNode root, String fieldName) {
        JsonNode node = root.path(fieldName);
        return node.isTextual() ? node.asText() : null;
    }

}
