package com.example.collegefreshmanhelper.admin.service;

import com.example.collegefreshmanhelper.admin.dto.AdminKnowledgeCandidateDraftRequest;
import com.example.collegefreshmanhelper.admin.entity.KnowledgeExtractCandidate;
import com.example.collegefreshmanhelper.admin.vo.AdminKnowledgeCandidateScanResultVO;
import com.example.collegefreshmanhelper.admin.vo.AdminKnowledgeCandidateVO;
import com.example.collegefreshmanhelper.common.model.PageResult;

/**
 * 后台问题审核与知识候选管理服务。
 */
public interface AdminKnowledgeCandidateService {

    /**
     * 分页查询候选问题列表。
     */
    PageResult<AdminKnowledgeCandidateVO> pageCandidates(long pageNum, long pageSize, String keyword, Integer status, Integer sourceType);

    /**
     * 从论坛内容扫描并写入新的候选问题。
     */
    AdminKnowledgeCandidateScanResultVO scanCandidates(Long adminUserId);

    /**
     * 为指定候选问题生成知识草稿。
     */
    KnowledgeExtractCandidate generateDraft(Long adminUserId, Long candidateId);

    /**
     * 保存管理员手工编辑后的知识草稿。
     */
    KnowledgeExtractCandidate saveDraft(Long adminUserId, Long candidateId, AdminKnowledgeCandidateDraftRequest request);

    /**
     * 将候选问题审核通过并正式入库。
     */
    KnowledgeExtractCandidate approve(Long adminUserId, Long candidateId);

    /**
     * 驳回候选问题。
     */
    KnowledgeExtractCandidate reject(Long adminUserId, Long candidateId, String reason);
}
