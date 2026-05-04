package com.example.collegefreshmanhelper.rag.service;

import java.util.List;

public interface BailianEmbeddingService {

    /**
     * 判断当前 Embedding 能力是否可用。
     */
    boolean isAvailable();

    /**
     * 批量将文本转成向量，主要用于候选知识重排。
     */
    List<List<Double>> embedTexts(List<String> texts);

    /**
     * 将单个用户问题转成向量，主要用于在线检索。
     */
    List<Double> embedQuery(String text);
}
