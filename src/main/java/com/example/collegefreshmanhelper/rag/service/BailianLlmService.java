package com.example.collegefreshmanhelper.rag.service;

import com.example.collegefreshmanhelper.rag.vo.KnowledgeDraftVO;

import java.util.List;
import java.util.function.Consumer;

public interface BailianLlmService {

    /**
     * 判断当前 LLM 能力是否可用。
     */
    boolean isAvailable();

    /**
     * 基于给定知识片段生成流式回答。
     */
    String streamAnswerFromSources(String question, List<String> sources, Consumer<String> chunkConsumer);

    /**
     * 在没有知识命中时，生成流式谨慎回答。
     */
    String streamAnswerWithoutSources(String question, Consumer<String> chunkConsumer);

    /**
     * 将论坛原始内容提炼成可审核的知识草稿。
     */
    KnowledgeDraftVO generateKnowledgeDraft(String sourceTypeLabel, String title, String content);
}
