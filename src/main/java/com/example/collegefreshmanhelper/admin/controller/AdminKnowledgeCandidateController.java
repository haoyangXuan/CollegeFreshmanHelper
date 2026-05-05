package com.example.collegefreshmanhelper.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.collegefreshmanhelper.admin.dto.AdminKnowledgeCandidateDraftRequest;
import com.example.collegefreshmanhelper.admin.dto.AdminKnowledgeCandidateRejectRequest;
import com.example.collegefreshmanhelper.admin.entity.KnowledgeExtractCandidate;
import com.example.collegefreshmanhelper.admin.service.AdminKnowledgeCandidateService;
import com.example.collegefreshmanhelper.admin.vo.AdminKnowledgeCandidateScanResultVO;
import com.example.collegefreshmanhelper.admin.vo.AdminKnowledgeCandidateVO;
import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.common.model.PageResult;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台问题审核控制器。
 */
@RestController
@RequiredArgsConstructor
@SaCheckRole("admin")
@RequestMapping("/api/admin/knowledge/candidates")
public class AdminKnowledgeCandidateController {

    private final AdminKnowledgeCandidateService adminKnowledgeCandidateService;

    /**
     * 分页查询候选问题列表。
     */
    @GetMapping("/page")
    public ApiResponse<PageResult<AdminKnowledgeCandidateVO>> pageCandidates(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer sourceType) {
        return ApiResponse.success(adminKnowledgeCandidateService.pageCandidates(pageNum, pageSize, keyword, status, sourceType));
    }

    /**
     * 扫描论坛内容并生成新的候选问题。
     */
    @PostMapping("/scan")
    public ApiResponse<AdminKnowledgeCandidateScanResultVO> scanCandidates() {
        return ApiResponse.success(adminKnowledgeCandidateService.scanCandidates(LoginUserContext.getCurrentUserId()));
    }

    /**
     * 使用大模型为候选问题生成知识草稿。
     */
    @PostMapping("/{candidateId}/generate-draft")
    public ApiResponse<KnowledgeExtractCandidate> generateDraft(@PathVariable Long candidateId) {
        return ApiResponse.success(adminKnowledgeCandidateService.generateDraft(LoginUserContext.getCurrentUserId(), candidateId));
    }

    /**
     * 保存管理员编辑后的草稿内容。
     */
    @PutMapping("/{candidateId}/draft")
    public ApiResponse<KnowledgeExtractCandidate> saveDraft(
            @PathVariable Long candidateId,
            @Valid @RequestBody AdminKnowledgeCandidateDraftRequest request) {
        return ApiResponse.success(adminKnowledgeCandidateService.saveDraft(LoginUserContext.getCurrentUserId(), candidateId, request));
    }

    /**
     * 将候选问题审核通过并正式入知识库。
     */
    @PostMapping("/{candidateId}/approve")
    public ApiResponse<KnowledgeExtractCandidate> approve(@PathVariable Long candidateId) {
        return ApiResponse.success(adminKnowledgeCandidateService.approve(LoginUserContext.getCurrentUserId(), candidateId));
    }

    /**
     * 驳回指定候选问题。
     */
    @PostMapping("/{candidateId}/reject")
    public ApiResponse<KnowledgeExtractCandidate> reject(
            @PathVariable Long candidateId,
            @Valid @RequestBody AdminKnowledgeCandidateRejectRequest request) {
        return ApiResponse.success(adminKnowledgeCandidateService.reject(
                LoginUserContext.getCurrentUserId(), candidateId, request.getReason()
        ));
    }
}
