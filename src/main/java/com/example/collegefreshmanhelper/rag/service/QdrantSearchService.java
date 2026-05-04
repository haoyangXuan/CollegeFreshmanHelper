package com.example.collegefreshmanhelper.rag.service;

import com.example.collegefreshmanhelper.rag.vo.QdrantHitVO;

import java.util.List;

public interface QdrantSearchService {

    /**
     * 判断当前 Qdrant 在线检索能力是否可用。
     */
    boolean isAvailable();

    /**
     * 使用问题向量到指定集合中检索相似知识。
     */
    List<QdrantHitVO> search(List<Double> vector, String collectionName, int limit);
}
