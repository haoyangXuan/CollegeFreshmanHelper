package com.example.collegefreshmanhelper.knowledge.service;

import com.example.collegefreshmanhelper.admin.entity.KnowledgeExtractCandidate;
import com.example.collegefreshmanhelper.admin.entity.KnowledgeQaTrace;

/**
 * 负责将审核通过的候选知识正式写入知识库并同步检索层。
 */
public interface KnowledgeIngestionService {

    /**
     * 将候选知识入库到 MySQL，并同步写入 Qdrant。
     */
    KnowledgeQaTrace ingestCandidate(Long adminUserId, KnowledgeExtractCandidate candidate);

    /**
     * 将管理员手动录入的知识同步到 Qdrant。
     */
    KnowledgeQaTrace ingestManualKnowledge(KnowledgeQaTrace trace);
}
