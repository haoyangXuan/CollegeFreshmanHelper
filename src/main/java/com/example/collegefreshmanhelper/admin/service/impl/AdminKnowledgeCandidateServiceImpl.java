package com.example.collegefreshmanhelper.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.collegefreshmanhelper.admin.dto.AdminKnowledgeCandidateDraftRequest;
import com.example.collegefreshmanhelper.admin.entity.KnowledgeExtractCandidate;
import com.example.collegefreshmanhelper.admin.entity.KnowledgeQaTrace;
import com.example.collegefreshmanhelper.admin.mapper.KnowledgeExtractCandidateMapper;
import com.example.collegefreshmanhelper.admin.mapper.KnowledgeQaTraceMapper;
import com.example.collegefreshmanhelper.admin.service.AdminKnowledgeCandidateService;
import com.example.collegefreshmanhelper.admin.service.AdminOperationLogService;
import com.example.collegefreshmanhelper.admin.vo.AdminKnowledgeCandidateScanResultVO;
import com.example.collegefreshmanhelper.admin.vo.AdminKnowledgeCandidateVO;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.common.model.PageResult;
import com.example.collegefreshmanhelper.forum.entity.ForumPost;
import com.example.collegefreshmanhelper.forum.entity.ForumReply;
import com.example.collegefreshmanhelper.forum.mapper.ForumPostMapper;
import com.example.collegefreshmanhelper.forum.mapper.ForumReplyMapper;
import com.example.collegefreshmanhelper.knowledge.service.KnowledgeIngestionService;
import com.example.collegefreshmanhelper.rag.service.BailianLlmService;
import com.example.collegefreshmanhelper.rag.vo.KnowledgeDraftVO;
import com.example.collegefreshmanhelper.user.entity.SysUser;
import com.example.collegefreshmanhelper.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 后台候选问题审核服务实现。
 */
@Service
@RequiredArgsConstructor
public class AdminKnowledgeCandidateServiceImpl implements AdminKnowledgeCandidateService {

    private static final int SOURCE_TYPE_POST = 1;
    private static final int SOURCE_TYPE_REPLY = 2;

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_REVIEWING = 1;
    private static final int STATUS_REJECTED = 2;
    private static final int STATUS_IMPORTED = 3;

    private final KnowledgeExtractCandidateMapper knowledgeExtractCandidateMapper;
    private final KnowledgeQaTraceMapper knowledgeQaTraceMapper;
    private final ForumPostMapper forumPostMapper;
    private final ForumReplyMapper forumReplyMapper;
    private final UserService userService;
    private final BailianLlmService bailianLlmService;
    private final KnowledgeIngestionService knowledgeIngestionService;
    private final AdminOperationLogService adminOperationLogService;

    /**
     * 分页查询候选问题。
     */
    @Override
    public PageResult<AdminKnowledgeCandidateVO> pageCandidates(long pageNum, long pageSize, String keyword, Integer status, Integer sourceType) {
        Page<KnowledgeExtractCandidate> page = new Page<>(pageNum, pageSize);
        Page<KnowledgeExtractCandidate> query = knowledgeExtractCandidateMapper.selectPage(page,
                new LambdaQueryWrapper<KnowledgeExtractCandidate>()
                        .eq(status != null, KnowledgeExtractCandidate::getStatus, status)
                        .eq(sourceType != null, KnowledgeExtractCandidate::getSourceType, sourceType)
                        .and(StringUtils.hasText(keyword), wrapper -> wrapper
                                .like(KnowledgeExtractCandidate::getTitleSnapshot, keyword.trim())
                                .or()
                                .like(KnowledgeExtractCandidate::getContentSnapshot, keyword.trim())
                                .or()
                                .like(KnowledgeExtractCandidate::getDraftQuestion, keyword.trim())
                                .or()
                                .like(KnowledgeExtractCandidate::getDraftAnswer, keyword.trim()))
                        .eq(KnowledgeExtractCandidate::getDeleted, 0)
                        .orderByAsc(KnowledgeExtractCandidate::getStatus)
                        .orderByDesc(KnowledgeExtractCandidate::getCreatedAt));

        Set<Long> userIds = query.getRecords().stream()
                .flatMap(item -> java.util.stream.Stream.of(item.getContributorUserId(), item.getReviewAdminId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, SysUser> userMap = loadUserMap(userIds);

        Page<AdminKnowledgeCandidateVO> resultPage = new Page<>(query.getCurrent(), query.getSize(), query.getTotal());
        resultPage.setRecords(query.getRecords().stream().map(item -> toVO(item, userMap)).toList());
        return PageResult.of(resultPage);
    }

    /**
     * 扫描论坛内容并创建候选问题。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminKnowledgeCandidateScanResultVO scanCandidates(Long adminUserId) {
        int createdCount = 0;
        int skippedCount = 0;

        for (ForumReply reply : listReplyCandidates()) {
            if (existsCandidateByReplyId(reply.getId()) || existsKnowledgeByReplyId(reply.getId())) {
                skippedCount += 1;
                continue;
            }
            ForumPost post = forumPostMapper.selectById(reply.getPostId());
            if (post == null || post.getDeleted() != null && post.getDeleted() == 1) {
                skippedCount += 1;
                continue;
            }
            knowledgeExtractCandidateMapper.insert(buildReplyCandidate(post, reply));
            markReplyQaSyncStatus(reply.getId(), 1);
            createdCount += 1;
        }

        for (ForumPost post : listPostCandidates()) {
            if (existsCandidateByPostId(post.getId()) || existsKnowledgeByPostId(post.getId())) {
                skippedCount += 1;
                continue;
            }
            knowledgeExtractCandidateMapper.insert(buildPostCandidate(post));
            createdCount += 1;
        }

        adminOperationLogService.record(adminUserId, 4, null, "SCAN_KNOWLEDGE_CANDIDATES", null,
                Map.of("createdCount", createdCount, "skippedCount", skippedCount), "后台扫描论坛候选问题");
        return new AdminKnowledgeCandidateScanResultVO(createdCount, skippedCount);
    }

    /**
     * 为候选问题生成知识草稿。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeExtractCandidate generateDraft(Long adminUserId, Long candidateId) {
        KnowledgeExtractCandidate candidate = requireCandidate(candidateId);
        KnowledgeExtractCandidate before = copy(candidate);

        KnowledgeDraftVO draft = null;
        try {
            draft = bailianLlmService.generateKnowledgeDraft(
                    sourceTypeLabel(candidate.getSourceType()),
                    candidate.getTitleSnapshot(),
                    candidate.getContentSnapshot()
            );
        } catch (Exception ignored) {
            // 提炼模型失败时回退到本地草稿生成，避免后台完全不可用。
        }
        if (draft == null || !StringUtils.hasText(draft.getQuestionText())) {
            draft = buildFallbackDraft(candidate);
        }

        candidate.setDraftQuestion(trimToNull(draft.getQuestionText()));
        candidate.setDraftAnswer(resolveDraftAnswer(candidate));
        candidate.setDraftContext(trimToNull(draft.getContextText()));
        candidate.setDraftCategory(trimToNull(draft.getCategory()));
        candidate.setStatus(STATUS_REVIEWING);
        candidate.setReviewAdminId(adminUserId);
        candidate.setReviewRemark("已生成知识草稿");
        knowledgeExtractCandidateMapper.updateById(candidate);

        adminOperationLogService.record(adminUserId, 4, candidate.getId(), "GENERATE_KNOWLEDGE_DRAFT", before, candidate, "后台生成知识草稿");
        return candidate;
    }

    /**
     * 保存管理员编辑后的草稿内容。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeExtractCandidate saveDraft(Long adminUserId, Long candidateId, AdminKnowledgeCandidateDraftRequest request) {
        KnowledgeExtractCandidate candidate = requireCandidate(candidateId);
        KnowledgeExtractCandidate before = copy(candidate);

        candidate.setDraftQuestion(request.getQuestionText().trim());
        candidate.setDraftAnswer(request.getAnswerText().trim());
        candidate.setDraftCategory(trimToNull(request.getCategory()));
        candidate.setDraftContext(resolveContext(request, candidate));
        candidate.setStatus(STATUS_REVIEWING);
        candidate.setReviewAdminId(adminUserId);
        candidate.setReviewRemark("管理员更新草稿");
        knowledgeExtractCandidateMapper.updateById(candidate);

        adminOperationLogService.record(adminUserId, 4, candidate.getId(), "UPDATE_KNOWLEDGE_DRAFT", before, candidate, "后台编辑知识草稿");
        return candidate;
    }

    /**
     * 将候选问题审核通过并正式入库。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeExtractCandidate approve(Long adminUserId, Long candidateId) {
        KnowledgeExtractCandidate candidate = requireCandidate(candidateId);
        KnowledgeExtractCandidate before = copy(candidate);

        KnowledgeQaTrace trace = knowledgeIngestionService.ingestCandidate(adminUserId, candidate);
        candidate.setImportedKnowledgeId(trace.getId());
        candidate.setStatus(STATUS_IMPORTED);
        candidate.setReviewAdminId(adminUserId);
        candidate.setReviewRemark("已审核通过并入知识库");
        knowledgeExtractCandidateMapper.updateById(candidate);

        if (candidate.getSourceReplyId() != null) {
            markReplyQaSyncStatus(candidate.getSourceReplyId(), 2);
        }
        adminOperationLogService.record(adminUserId, 4, candidate.getId(), "APPROVE_KNOWLEDGE_CANDIDATE", before, candidate, "后台审核通过候选问题");
        return candidate;
    }

    /**
     * 驳回候选问题并记录原因。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeExtractCandidate reject(Long adminUserId, Long candidateId, String reason) {
        KnowledgeExtractCandidate candidate = requireCandidate(candidateId);
        KnowledgeExtractCandidate before = copy(candidate);

        candidate.setStatus(STATUS_REJECTED);
        candidate.setReviewAdminId(adminUserId);
        candidate.setReviewRemark(reason.trim());
        knowledgeExtractCandidateMapper.updateById(candidate);

        if (candidate.getSourceReplyId() != null) {
            markReplyQaSyncStatus(candidate.getSourceReplyId(), 0);
        }
        adminOperationLogService.record(adminUserId, 4, candidate.getId(), "REJECT_KNOWLEDGE_CANDIDATE", before, candidate, reason);
        return candidate;
    }

    /**
     * 查询符合规则的回复候选。
     */
    private List<ForumReply> listReplyCandidates() {
        return forumReplyMapper.selectList(new LambdaQueryWrapper<ForumReply>()
                .eq(ForumReply::getDeleted, 0)
                .eq(ForumReply::getStatus, 1)
                .eq(ForumReply::getVisibility, 1)
                .ge(ForumReply::getLikeCount, 10)
                .eq(ForumReply::getQaSyncStatus, 0)
                .orderByDesc(ForumReply::getLikeCount)
                .last("LIMIT 50"))
                .stream()
                .filter(reply -> lengthOf(reply.getContent()) >= 10)
                .toList();
    }

    /**
     * 查询符合规则的帖子候选。
     */
    private List<ForumPost> listPostCandidates() {
        return forumPostMapper.selectList(new LambdaQueryWrapper<ForumPost>()
                .eq(ForumPost::getDeleted, 0)
                .eq(ForumPost::getStatus, 1)
                .eq(ForumPost::getVisibility, 1)
                .ge(ForumPost::getLikeCount, 5)
                .ge(ForumPost::getReplyCount, 2)
                .orderByDesc(ForumPost::getLikeCount)
                .last("LIMIT 30"))
                .stream()
                .filter(post -> lengthOf(post.getContent()) >= 10)
                .toList();
    }

    /**
     * 构造来源于回复的候选记录。
     */
    private KnowledgeExtractCandidate buildReplyCandidate(ForumPost post, ForumReply reply) {
        KnowledgeExtractCandidate candidate = new KnowledgeExtractCandidate();
        candidate.setSourceType(SOURCE_TYPE_REPLY);
        candidate.setSourcePostId(reply.getPostId());
        candidate.setSourceReplyId(reply.getId());
        candidate.setContributorUserId(reply.getUserId());
        candidate.setTitleSnapshot(post.getTitle());
        candidate.setContentSnapshot(reply.getContent());
        candidate.setLikeCountSnapshot(defaultZero(reply.getLikeCount()));
        candidate.setReplyCountSnapshot(0);
        candidate.setStatus(STATUS_PENDING);
        candidate.setDeleted(0);
        return candidate;
    }

    /**
     * 构造来源于帖子的候选记录。
     */
    private KnowledgeExtractCandidate buildPostCandidate(ForumPost post) {
        KnowledgeExtractCandidate candidate = new KnowledgeExtractCandidate();
        candidate.setSourceType(SOURCE_TYPE_POST);
        candidate.setSourcePostId(post.getId());
        candidate.setContributorUserId(post.getUserId());
        candidate.setTitleSnapshot(post.getTitle());
        candidate.setContentSnapshot(post.getContent());
        candidate.setLikeCountSnapshot(defaultZero(post.getLikeCount()));
        candidate.setReplyCountSnapshot(defaultZero(post.getReplyCount()));
        candidate.setStatus(STATUS_PENDING);
        candidate.setDeleted(0);
        return candidate;
    }

    /**
     * 在模型不可用或输出异常时生成兜底草稿。
     */
    private KnowledgeDraftVO buildFallbackDraft(KnowledgeExtractCandidate candidate) {
        KnowledgeDraftVO draft = new KnowledgeDraftVO();
        if (candidate.getSourceType() != null && candidate.getSourceType() == SOURCE_TYPE_REPLY) {
            draft.setQuestionText("关于“" + defaultTitle(candidate.getTitleSnapshot()) + "”应该怎么处理？");
            draft.setContextText(buildFallbackContext(candidate));
        } else {
            draft.setQuestionText(trimToNull(candidate.getTitleSnapshot()));
            draft.setContextText(buildFallbackContext(candidate));
        }
        draft.setCategory(null);
        return draft;
    }

    /**
     * 拼出本地草稿的上下文说明。
     */
    private String buildFallbackContext(KnowledgeExtractCandidate candidate) {
        StringBuilder builder = new StringBuilder();
        if (StringUtils.hasText(candidate.getTitleSnapshot())) {
            builder.append("标题：").append(candidate.getTitleSnapshot().trim()).append("\n");
        }
        builder.append("原始内容：").append(candidate.getContentSnapshot().trim());
        return builder.toString();
    }

    /**
     * 组装前端需要的候选对象。
     */
    private AdminKnowledgeCandidateVO toVO(KnowledgeExtractCandidate candidate, Map<Long, SysUser> userMap) {
        AdminKnowledgeCandidateVO vo = new AdminKnowledgeCandidateVO();
        vo.setId(candidate.getId());
        vo.setSourceType(candidate.getSourceType());
        vo.setSourcePostId(candidate.getSourcePostId());
        vo.setSourceReplyId(candidate.getSourceReplyId());
        vo.setContributorUserId(candidate.getContributorUserId());
        vo.setContributorNickname(resolveNickname(userMap.get(candidate.getContributorUserId())));
        vo.setTitleSnapshot(candidate.getTitleSnapshot());
        vo.setContentSnapshot(candidate.getContentSnapshot());
        vo.setLikeCountSnapshot(defaultZero(candidate.getLikeCountSnapshot()));
        vo.setReplyCountSnapshot(defaultZero(candidate.getReplyCountSnapshot()));
        vo.setStatus(candidate.getStatus());
        vo.setDraftQuestion(candidate.getDraftQuestion());
        vo.setDraftAnswer(candidate.getDraftAnswer());
        vo.setDraftContext(candidate.getDraftContext());
        vo.setDraftCategory(candidate.getDraftCategory());
        vo.setReviewAdminId(candidate.getReviewAdminId());
        vo.setReviewAdminNickname(resolveNickname(userMap.get(candidate.getReviewAdminId())));
        vo.setReviewRemark(candidate.getReviewRemark());
        vo.setImportedKnowledgeId(candidate.getImportedKnowledgeId());
        vo.setCreatedAt(candidate.getCreatedAt());
        vo.setUpdatedAt(candidate.getUpdatedAt());
        return vo;
    }

    /**
     * 根据 ID 读取候选记录，不存在时抛业务异常。
     */
    private KnowledgeExtractCandidate requireCandidate(Long candidateId) {
        KnowledgeExtractCandidate candidate = knowledgeExtractCandidateMapper.selectById(candidateId);
        if (candidate == null || (candidate.getDeleted() != null && candidate.getDeleted() == 1)) {
            throw new BusinessException("候选问题不存在");
        }
        return candidate;
    }

    /**
     * 从用户表加载需要展示的昵称映射。
     */
    private Map<Long, SysUser> loadUserMap(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
    }

    /**
     * 判断回复是否已存在候选记录。
     */
    private boolean existsCandidateByReplyId(Long replyId) {
        if (replyId == null) {
            return false;
        }
        return knowledgeExtractCandidateMapper.selectCount(new LambdaQueryWrapper<KnowledgeExtractCandidate>()
                .eq(KnowledgeExtractCandidate::getSourceReplyId, replyId)
                .eq(KnowledgeExtractCandidate::getDeleted, 0)) > 0;
    }

    /**
     * 判断帖子是否已存在候选记录。
     */
    private boolean existsCandidateByPostId(Long postId) {
        if (postId == null) {
            return false;
        }
        return knowledgeExtractCandidateMapper.selectCount(new LambdaQueryWrapper<KnowledgeExtractCandidate>()
                .eq(KnowledgeExtractCandidate::getSourcePostId, postId)
                .isNull(KnowledgeExtractCandidate::getSourceReplyId)
                .eq(KnowledgeExtractCandidate::getDeleted, 0)) > 0;
    }

    /**
     * 判断回复是否已经被正式入知识库。
     */
    private boolean existsKnowledgeByReplyId(Long replyId) {
        if (replyId == null) {
            return false;
        }
        return knowledgeQaTraceMapper.selectCount(new LambdaQueryWrapper<KnowledgeQaTrace>()
                .eq(KnowledgeQaTrace::getSourceReplyId, replyId)) > 0;
    }

    /**
     * 判断帖子是否已经被正式入知识库。
     */
    private boolean existsKnowledgeByPostId(Long postId) {
        if (postId == null) {
            return false;
        }
        return knowledgeQaTraceMapper.selectCount(new LambdaQueryWrapper<KnowledgeQaTrace>()
                .eq(KnowledgeQaTrace::getSourcePostId, postId)
                .isNull(KnowledgeQaTrace::getSourceReplyId)) > 0;
    }

    /**
     * 更新论坛回复的知识同步状态。
     */
    private void markReplyQaSyncStatus(Long replyId, int qaSyncStatus) {
        ForumReply reply = forumReplyMapper.selectById(replyId);
        if (reply == null) {
            return;
        }
        reply.setQaSyncStatus(qaSyncStatus);
        forumReplyMapper.updateById(reply);
    }

    /**
     * 为不同来源类型返回可读标签。
     */
    private String sourceTypeLabel(Integer sourceType) {
        if (sourceType != null && sourceType == SOURCE_TYPE_REPLY) {
            return "论坛回复";
        }
        return "论坛帖子";
    }

    /**
     * 生成默认标题，避免兜底草稿出现空标题。
     */
    private String defaultTitle(String titleSnapshot) {
        return StringUtils.hasText(titleSnapshot) ? titleSnapshot.trim() : "该问题";
    }

    /**
     * 生成草稿时保留当前答案正文，优先保留已存在的人工答案，否则回退到论坛原文。
     */
    private String resolveDraftAnswer(KnowledgeExtractCandidate candidate) {
        if (StringUtils.hasText(candidate.getDraftAnswer())) {
            return candidate.getDraftAnswer().trim();
        }
        return trimToNull(candidate.getContentSnapshot());
    }

    /**
     * 优先使用管理员填写的上下文，否则回退为自动拼接。
     */
    private String resolveContext(AdminKnowledgeCandidateDraftRequest request, KnowledgeExtractCandidate candidate) {
        if (StringUtils.hasText(request.getContextText())) {
            return request.getContextText().trim();
        }
        return buildFallbackContext(candidate);
    }

    /**
     * 创建一份用于日志记录的候选快照。
     */
    private KnowledgeExtractCandidate copy(KnowledgeExtractCandidate source) {
        KnowledgeExtractCandidate target = new KnowledgeExtractCandidate();
        target.setId(source.getId());
        target.setStatus(source.getStatus());
        target.setDraftQuestion(source.getDraftQuestion());
        target.setDraftAnswer(source.getDraftAnswer());
        target.setDraftContext(source.getDraftContext());
        target.setDraftCategory(source.getDraftCategory());
        target.setReviewAdminId(source.getReviewAdminId());
        target.setReviewRemark(source.getReviewRemark());
        target.setImportedKnowledgeId(source.getImportedKnowledgeId());
        return target;
    }

    /**
     * 获取用户昵称。
     */
    private String resolveNickname(SysUser user) {
        return user == null ? null : user.getNickname();
    }

    /**
     * 返回文本长度，供候选阈值筛选使用。
     */
    private int lengthOf(String value) {
        return StringUtils.hasText(value) ? value.trim().length() : 0;
    }

    /**
     * 统一处理可空文本。
     */
    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * 将可空数字转换为 0。
     */
    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }
}
