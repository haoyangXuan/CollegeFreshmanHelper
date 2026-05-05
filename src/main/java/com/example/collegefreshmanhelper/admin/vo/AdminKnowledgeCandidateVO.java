package com.example.collegefreshmanhelper.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台问题审核页展示的候选知识对象。
 */
@Data
public class AdminKnowledgeCandidateVO {

    private Long id;
    private Integer sourceType;
    private Long sourcePostId;
    private Long sourceReplyId;
    private Long contributorUserId;
    private String contributorNickname;
    private String titleSnapshot;
    private String contentSnapshot;
    private Integer likeCountSnapshot;
    private Integer replyCountSnapshot;
    private Integer status;
    private String draftQuestion;
    private String draftAnswer;
    private String draftContext;
    private String draftCategory;
    private Long reviewAdminId;
    private String reviewAdminNickname;
    private String reviewRemark;
    private Long importedKnowledgeId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
