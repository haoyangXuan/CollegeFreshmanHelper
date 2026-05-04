package com.example.collegefreshmanhelper.rag.service.impl;

import com.example.collegefreshmanhelper.admin.entity.KnowledgeQaTrace;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.knowledge.service.KnowledgeTraceService;
import com.example.collegefreshmanhelper.rag.config.BailianProperties;
import com.example.collegefreshmanhelper.rag.config.QdrantProperties;
import com.example.collegefreshmanhelper.rag.dto.AssistantStreamAskRequest;
import com.example.collegefreshmanhelper.rag.service.BailianEmbeddingService;
import com.example.collegefreshmanhelper.rag.service.BailianLlmService;
import com.example.collegefreshmanhelper.rag.service.QdrantSearchService;
import com.example.collegefreshmanhelper.rag.service.RagQueryService;
import com.example.collegefreshmanhelper.rag.vo.AssistantSourceVO;
import com.example.collegefreshmanhelper.rag.vo.AssistantStreamChunkVO;
import com.example.collegefreshmanhelper.rag.vo.QdrantHitVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class RagQueryServiceImpl implements RagQueryService {

    private static final int MAX_MATCHED_SOURCES = 5;
    private static final String NO_CONTENT_MESSAGE = "当前知识库没有相关内容，你可以前往论坛交流一下哦～";
    private static final String SEARCH_UNAVAILABLE_MESSAGE = "当前检索不可用";

    private final KnowledgeTraceService knowledgeTraceService;
    private final BailianProperties bailianProperties;
    private final QdrantProperties qdrantProperties;
    private final BailianEmbeddingService bailianEmbeddingService;
    private final BailianLlmService bailianLlmService;
    private final QdrantSearchService qdrantSearchService;

    /**
     * 处理流式问答请求，先发元信息，再持续输出答案分块，最后发结束帧。
     */
    @Override
    public void streamAsk(AssistantStreamAskRequest request, Consumer<AssistantStreamChunkVO> chunkConsumer) {
        try {
            ResolvedAnswer resolved = resolve(request);
            List<AssistantSourceVO> sources = resolved.topMatches().stream().map(item -> toSource(item.knowledge())).toList();
            chunkConsumer.accept(metaChunk(resolved.question(), resolved.topMatches().size(), resolved.topMatches().isEmpty(), sources));

            String answer;
            if (resolved.topMatches().isEmpty()) {
                answer = NO_CONTENT_MESSAGE;
                streamText(answer, chunkConsumer);
            } else {
                answer = buildAnswerStream(resolved.question(), resolved.category(), resolved.topMatches(), chunkConsumer);
            }
            chunkConsumer.accept(doneChunk(resolved.question(), answer, resolved.topMatches().size(), resolved.topMatches().isEmpty(), sources));
        } catch (Exception exception) {
            String question = normalize(request.getQuestion());
            String message = exception instanceof BusinessException ? normalize(exception.getMessage()) : SEARCH_UNAVAILABLE_MESSAGE;
            if (!StringUtils.hasText(message)) {
                message = SEARCH_UNAVAILABLE_MESSAGE;
            }
            chunkConsumer.accept(metaChunk(question, 0, true, List.of()));
            streamText(message, chunkConsumer);
            chunkConsumer.accept(doneChunk(question, message, 0, true, List.of()));
        }
    }

    /**
     * 为一次问答请求完成检索阶段，仅使用 Qdrant 在线召回。
     */
    private ResolvedAnswer resolve(AssistantStreamAskRequest request) {
        String question = normalize(request.getQuestion());
        String category = normalize(request.getCategory());
        if (!StringUtils.hasText(question)) {
            return new ResolvedAnswer(question, category, List.of());
        }
        return new ResolvedAnswer(question, category, searchKnowledgeByQdrant(question).stream()
                .limit(MAX_MATCHED_SOURCES)
                .toList());
    }

    /**
     * 使用“问题 embedding -> Qdrant 检索 -> knowledge_id 回表”的主链路获取候选知识。
     */
    private List<ScoredKnowledge> searchKnowledgeByQdrant(String question) {
        if (!bailianEmbeddingService.isAvailable() || !qdrantSearchService.isAvailable()) {
            throw new BusinessException(SEARCH_UNAVAILABLE_MESSAGE);
        }
        List<Double> vector = bailianEmbeddingService.embedQuery(question);
        if (vector == null || vector.isEmpty()) {
            throw new BusinessException(SEARCH_UNAVAILABLE_MESSAGE);
        }

        List<QdrantHitVO> hits;
        try {
            hits = qdrantSearchService.search(vector, qdrantProperties.getCollectionName(), qdrantProperties.getSearchLimit());
        } catch (Exception exception) {
            throw new BusinessException(NO_CONTENT_MESSAGE);
        }
        if (hits.isEmpty()) {
            return List.of();
        }

        List<QdrantHitVO> filteredHits = hits.stream()
                .filter(hit -> hit.getKnowledgeId() != null)
                .filter(hit -> hit.getScore() != null && hit.getScore() >= qdrantProperties.getScoreThreshold())
                .toList();
        if (filteredHits.isEmpty()) {
            return List.of();
        }

        List<Long> knowledgeIds = filteredHits.stream().map(QdrantHitVO::getKnowledgeId).toList();
        Map<Long, KnowledgeQaTrace> knowledgeMap = knowledgeTraceService.getEnabledMapByIds(knowledgeIds);
        if (knowledgeMap.isEmpty()) {
            return List.of();
        }

        List<ScoredKnowledge> matches = new ArrayList<>();
        for (QdrantHitVO hit : filteredHits) {
            KnowledgeQaTrace knowledge = knowledgeMap.get(hit.getKnowledgeId());
            if (knowledge == null) {
                continue;
            }
            matches.add(new ScoredKnowledge(knowledge, normalizeScore(hit.getScore())));
        }
        return matches;
    }

    /**
     * 在流式链路降级时，本地拼接一个完整答案再按块输出。
     */
    private String buildLocalFallbackAnswer(List<ScoredKnowledge> matches) {
        List<String> lines = new ArrayList<>();
        lines.add("根据当前知识库，先给你一个可直接参考的回答：");
        lines.add("");

        KnowledgeQaTrace primary = matches.get(0).knowledge();
        lines.add("1. " + compact(primary.getAnswerText()));

        if (matches.size() > 1) {
            lines.add("");
            lines.add("补充参考：");
            int index = 2;
            for (ScoredKnowledge match : matches.subList(1, matches.size())) {
                lines.add(index + ". " + compact(match.knowledge().getAnswerText()));
                index += 1;
            }
        }

        lines.add("");
        lines.add("当前回答基于知识库中的相近问答片段整理而成。");
        lines.add("如果你想确认细节或你的情况更特殊，可以继续追问，或结合下方来源回看原始知识条目。");
        return String.join("\n", lines);
    }

    /**
     * 在有知识命中的场景下生成流式答案，优先使用 LLM 流式输出。
     */
    private String buildAnswerStream(String question, String category, List<ScoredKnowledge> matches, Consumer<AssistantStreamChunkVO> chunkConsumer) {
        if (bailianLlmService.isAvailable()) {
            try {
                List<String> sources = matches.stream()
                        .limit(Math.max(1, bailianProperties.getLlmSourceLimit()))
                        .map(item -> formatSourceForLlm(item.knowledge()))
                        .toList();
                String streamed = bailianLlmService.streamAnswerFromSources(question, sources, chunk -> {
                    if (StringUtils.hasText(chunk)) {
                        chunkConsumer.accept(deltaChunk(chunk));
                    }
                });
                if (StringUtils.hasText(streamed)) {
                    return streamed;
                }
            } catch (Exception ignored) {
                // 流式 LLM 失败时降级到本地拼接答案，避免前端一直无内容。
            }
        }
        String fallbackAnswer = buildLocalFallbackAnswer(matches);
        streamText(fallbackAnswer, chunkConsumer);
        return fallbackAnswer;
    }
    /**
     * 将一段完整文本按固定长度切成多个 delta 分块输出。
     */
    private void streamText(String text, Consumer<AssistantStreamChunkVO> chunkConsumer) {
        if (!StringUtils.hasText(text)) {
            return;
        }
        int step = 24;
        for (int index = 0; index < text.length(); index += step) {
            int end = Math.min(index + step, text.length());
            chunkConsumer.accept(deltaChunk(text.substring(index, end)));
        }
    }

    /**
     * 构造流式开始时的元信息分块。
     */
    private AssistantStreamChunkVO metaChunk(String question, int matchedCount, boolean fallback, List<AssistantSourceVO> sources) {
        AssistantStreamChunkVO chunk = new AssistantStreamChunkVO();
        chunk.setType("meta");
        chunk.setQuestion(question);
        chunk.setMatchedCount(matchedCount);
        chunk.setFallback(fallback);
        chunk.setSources(sources);
        return chunk;
    }

    /**
     * 构造携带正文增量内容的流式分块。
     */
    private AssistantStreamChunkVO deltaChunk(String content) {
        AssistantStreamChunkVO chunk = new AssistantStreamChunkVO();
        chunk.setType("delta");
        chunk.setContent(content);
        return chunk;
    }

    /**
     * 构造流式结束时的总结分块。
     */
    private AssistantStreamChunkVO doneChunk(String question, String answer, int matchedCount, boolean fallback, List<AssistantSourceVO> sources) {
        AssistantStreamChunkVO chunk = new AssistantStreamChunkVO();
        chunk.setType("done");
        chunk.setQuestion(question);
        chunk.setAnswer(answer);
        chunk.setMatchedCount(matchedCount);
        chunk.setFallback(fallback);
        chunk.setSources(sources);
        return chunk;
    }

    /**
     * 将知识实体转换成前端展示用的来源对象。
     */
    private AssistantSourceVO toSource(KnowledgeQaTrace knowledge) {
        AssistantSourceVO source = new AssistantSourceVO();
        source.setKnowledgeId(knowledge.getId());
        source.setQuestionText(knowledge.getQuestionText());
        source.setAnswerText(compact(knowledge.getAnswerText()));
        source.setCategory(knowledge.getCategory());
        source.setSourcePostId(knowledge.getSourcePostId());
        source.setSourceReplyId(knowledge.getSourceReplyId());
        source.setContributorUserId(knowledge.getContributorUserId());
        source.setSourceLabel(resolveSourceLabel(knowledge));
        return source;
    }

    /**
     * 根据知识条目的来源字段生成用户可读的来源标签。
     */
    private String resolveSourceLabel(KnowledgeQaTrace knowledge) {
        if (knowledge.getSourceReplyId() != null) {
            return "来源于论坛回复";
        }
        if (knowledge.getSourcePostId() != null) {
            return "来源于论坛帖子";
        }
        if (knowledge.getCreatedByAdminId() != null) {
            return "后台手动录入";
        }
        return "知识库条目";
    }

    /**
     * 将知识条目压缩成适合发给 LLM 的来源片段描述。
     */
    private String formatSourceForLlm(KnowledgeQaTrace knowledge) {
        StringBuilder builder = new StringBuilder();
        if (StringUtils.hasText(knowledge.getCategory())) {
            builder.append("分类：").append(knowledge.getCategory()).append("；");
        }
        builder.append("问题：").append(normalize(knowledge.getQuestionText())).append("；");
        builder.append("答案：").append(normalize(knowledge.getAnswerText()));
        return builder.toString();
    }

    /**
     * 统一压缩连续空白，便于前端展示与来源摘要。
     */
    private String compact(String text) {
        return normalize(text).replaceAll("\\s+", " ");
    }

    /**
     * 统一做空值与首尾空白处理。
     */
    private String normalize(String text) {
        return StringUtils.hasText(text) ? text.trim() : "";
    }

    /**
     * 将 Qdrant 返回的浮点相似度放大成整数分，便于复用现有排序结构。
     */
    private int normalizeScore(Double score) {
        if (score == null) {
            return 0;
        }
        return (int) Math.round(score * 1000);
    }

    private record ScoredKnowledge(KnowledgeQaTrace knowledge, int score) {
    }

    private record ResolvedAnswer(String question, String category, List<ScoredKnowledge> topMatches) {
    }
}
