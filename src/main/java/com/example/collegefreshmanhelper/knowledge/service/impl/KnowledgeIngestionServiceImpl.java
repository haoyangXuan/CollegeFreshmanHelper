package com.example.collegefreshmanhelper.knowledge.service.impl;

import com.example.collegefreshmanhelper.admin.entity.KnowledgeExtractCandidate;
import com.example.collegefreshmanhelper.admin.entity.KnowledgeQaTrace;
import com.example.collegefreshmanhelper.admin.mapper.KnowledgeQaTraceMapper;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.knowledge.service.KnowledgeIngestionService;
import com.example.collegefreshmanhelper.rag.config.BailianProperties;
import com.example.collegefreshmanhelper.rag.config.QdrantProperties;
import com.example.collegefreshmanhelper.rag.service.BailianEmbeddingService;
import com.example.collegefreshmanhelper.user.service.UserStatsSyncService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 候选知识正式入库服务实现。
 */
@Service
@RequiredArgsConstructor
public class KnowledgeIngestionServiceImpl implements KnowledgeIngestionService {

    private static final int STATUS_PENDING_VECTOR = 1;
    private static final int STATUS_READY = 2;
    private static final int STATUS_FAILED = 3;

    private final KnowledgeQaTraceMapper knowledgeQaTraceMapper;
    private final BailianEmbeddingService bailianEmbeddingService;
    private final BailianProperties bailianProperties;
    private final QdrantProperties qdrantProperties;
    private final UserStatsSyncService userStatsSyncService;
    private final ObjectMapper objectMapper;

    /**
     * 将候选草稿写入知识表，并同步向量到 Qdrant。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeQaTrace ingestCandidate(Long adminUserId, KnowledgeExtractCandidate candidate) {
        validateCandidate(candidate);

        KnowledgeQaTrace trace = buildTrace(adminUserId, candidate);
        knowledgeQaTraceMapper.insert(trace);
        return syncTraceToQdrant(trace);
    }

    /**
     * 将管理员手动录入的知识同步到 Qdrant。
     *
     * <p>该方法不会重复插入 MySQL，只负责把现有知识记录向量化并写入检索库。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeQaTrace ingestManualKnowledge(KnowledgeQaTrace trace) {
        validateManualTrace(trace);
        return syncTraceToQdrant(trace);
    }

    /**
     * 检查候选记录是否具备可入库的草稿信息。
     */
    private void validateCandidate(KnowledgeExtractCandidate candidate) {
        if (candidate == null) {
            throw new BusinessException("候选问题不存在");
        }
        if (!StringUtils.hasText(candidate.getDraftQuestion()) || !StringUtils.hasText(candidate.getDraftAnswer())) {
            throw new BusinessException("候选问题还没有可用草稿");
        }
        if (!bailianEmbeddingService.isAvailable()) {
            throw new BusinessException("当前检索不可用");
        }
        if (!qdrantProperties.isEnabled() || !StringUtils.hasText(qdrantProperties.getBaseUrl())) {
            throw new BusinessException("当前检索不可用");
        }
    }

    /**
     * 校验手动录入知识是否具备同步条件。
     */
    private void validateManualTrace(KnowledgeQaTrace trace) {
        if (trace == null) {
            throw new BusinessException("知识条目不存在");
        }
        if (!StringUtils.hasText(trace.getQuestionText()) || !StringUtils.hasText(trace.getAnswerText())) {
            throw new BusinessException("知识条目缺少问答内容");
        }
        if (!bailianEmbeddingService.isAvailable()) {
            throw new BusinessException("当前检索不可用");
        }
        if (!qdrantProperties.isEnabled() || !StringUtils.hasText(qdrantProperties.getBaseUrl())) {
            throw new BusinessException("当前检索不可用");
        }
    }

    /**
     * 按论坛来源信息组装正式知识记录。
     */
    private KnowledgeQaTrace buildTrace(Long adminUserId, KnowledgeExtractCandidate candidate) {
        KnowledgeQaTrace trace = new KnowledgeQaTrace();
        trace.setSourceType(1);
        trace.setSourcePostId(candidate.getSourcePostId());
        trace.setSourceReplyId(candidate.getSourceReplyId());
        trace.setContributorUserId(candidate.getContributorUserId());
        trace.setCreatedByAdminId(adminUserId);
        trace.setSourcePostTitleSnapshot(candidate.getTitleSnapshot());
        if (candidate.getSourceType() != null && candidate.getSourceType() == 1) {
            trace.setSourcePostContentSnapshot(candidate.getContentSnapshot());
        } else {
            trace.setSourceReplyContentSnapshot(candidate.getContentSnapshot());
        }
        trace.setQuestionText(candidate.getDraftQuestion().trim());
        trace.setAnswerText(candidate.getDraftAnswer().trim());
        trace.setCategory(normalize(candidate.getDraftCategory()));
        trace.setQaJson(toQaJson(trace.getQuestionText(), trace.getAnswerText(), candidate.getDraftContext(), trace.getCategory()));
        trace.setContextText(resolveContext(candidate));
        trace.setCollectionName(resolveCollectionName());
        trace.setQdrantPointId(UUID.randomUUID().toString());
        trace.setVectorDimension(0);
        trace.setEmbeddingModel(resolveEmbeddingModel());
        trace.setLlmModel(resolveLlmModel());
        trace.setLikeCountSnapshot(defaultZero(candidate.getLikeCountSnapshot()));
        trace.setRewardPoints(0);
        trace.setStatus(STATUS_PENDING_VECTOR);
        return trace;
    }

    /**
     * 执行统一的向量化与 Qdrant 同步流程。
     *
     * <p>候选入库和管理员手动录入最终都走这条链路，避免两套逻辑分叉。
     */
    private KnowledgeQaTrace syncTraceToQdrant(KnowledgeQaTrace trace) {
        try {
            List<Double> vector = bailianEmbeddingService.embedQuery(trace.getContextText());
            if (vector == null || vector.isEmpty()) {
                throw new BusinessException("Embedding 生成失败");
            }
            trace.setVectorDimension(vector.size());
            upsertToQdrant(trace, vector);
            trace.setStatus(STATUS_READY);
            trace.setFailReason(null);
            trace.setSyncedAt(LocalDateTime.now());
            knowledgeQaTraceMapper.updateById(trace);
            syncContributorStats(trace.getContributorUserId());
            return trace;
        } catch (Exception exception) {
            trace.setStatus(STATUS_FAILED);
            trace.setFailReason(truncate(exception.getMessage(), 255));
            knowledgeQaTraceMapper.updateById(trace);
            syncContributorStats(trace.getContributorUserId());
            throw exception instanceof BusinessException
                    ? (BusinessException) exception
                    : new BusinessException("知识同步到检索库失败: " + exception.getMessage());
        }
    }

    /**
     * 将知识记录和向量写入 Qdrant collection。
     */
    private void upsertToQdrant(KnowledgeQaTrace trace, List<Double> vector) {
        Map<String, Object> point = new LinkedHashMap<>();
        point.put("id", trace.getQdrantPointId());
        point.put("vector", vector);
        point.put("payload", buildPayload(trace));

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("points", Collections.singletonList(point));

        RestClient.RequestBodySpec request = RestClient.builder()
                .baseUrl(qdrantProperties.getBaseUrl())
                .build()
                .put()
                .uri("/collections/" + trace.getCollectionName() + "/points?wait=true")
                .contentType(MediaType.APPLICATION_JSON);
        if (StringUtils.hasText(qdrantProperties.getApiKey())) {
            request.header("api-key", qdrantProperties.getApiKey().trim());
        }
        request.body(requestBody)
                .retrieve()
                .body(String.class);
    }

    /**
     * 构造写入 Qdrant 的 payload，保留最关键的回表字段。
     */
    private Map<String, Object> buildPayload(KnowledgeQaTrace trace) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("knowledge_id", trace.getId());
        payload.put("question_text", trace.getQuestionText());
        payload.put("answer_text", trace.getAnswerText());
        payload.put("category", trace.getCategory());
        return payload;
    }

    /**
     * 将草稿问答组装成结构化 JSON，便于后续排查与扩展。
     */
    private String toQaJson(String questionText, String answerText, String contextText, String category) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("questionText", questionText);
            payload.put("answerText", answerText);
            payload.put("contextText", contextText);
            payload.put("category", category);
            return objectMapper.writeValueAsString(payload);
        } catch (Exception exception) {
            return null;
        }
    }

    /**
     * 生成最终用于向量化的上下文文本。
     */
    private String resolveContext(KnowledgeExtractCandidate candidate) {
        if (StringUtils.hasText(candidate.getDraftContext())) {
            return candidate.getDraftContext().trim();
        }
        return "Q: " + candidate.getDraftQuestion().trim() + "\nA: " + candidate.getDraftAnswer().trim();
    }

    /**
     * 在入库成功或失败后刷新贡献者统计。
     */
    private void syncContributorStats(Long contributorUserId) {
        if (contributorUserId == null) {
            return;
        }
        userStatsSyncService.syncKnowledgeStatsForUsers(Collections.singleton(contributorUserId));
    }

    /**
     * 获取当前知识入库使用的 collection 名称。
     */
    private String resolveCollectionName() {
        return StringUtils.hasText(qdrantProperties.getCollectionName()) ? qdrantProperties.getCollectionName().trim() : "freshman_qa";
    }

    /**
     * 获取当前使用的 embedding 模型名。
     */
    private String resolveEmbeddingModel() {
        return StringUtils.hasText(bailianProperties.getEmbeddingModel()) ? bailianProperties.getEmbeddingModel().trim() : "text-embedding-v4";
    }

    /**
     * 获取当前使用的 LLM 模型名。
     */
    private String resolveLlmModel() {
        return StringUtils.hasText(bailianProperties.getLlmModel()) ? bailianProperties.getLlmModel().trim() : "qwen-plus";
    }

    /**
     * 统一处理可空文本字段。
     */
    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * 将可空数字字段安全转换为 0。
     */
    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * 截断错误信息，避免超过数据库字段上限。
     */
    private String truncate(String value, int maxLength) {
        if (!StringUtils.hasText(value) || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
