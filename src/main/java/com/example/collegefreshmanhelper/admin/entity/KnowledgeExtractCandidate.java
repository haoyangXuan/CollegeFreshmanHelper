package com.example.collegefreshmanhelper.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.collegefreshmanhelper.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 论坛内容提炼为知识前的候选记录。
 */
@Data
@TableName("knowledge_extract_candidate")
@EqualsAndHashCode(callSuper = true)
public class KnowledgeExtractCandidate extends BaseEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("source_type")
    private Integer sourceType;

    @TableField("source_post_id")
    private Long sourcePostId;

    @TableField("source_reply_id")
    private Long sourceReplyId;

    @TableField("contributor_user_id")
    private Long contributorUserId;

    @TableField("title_snapshot")
    private String titleSnapshot;

    @TableField("content_snapshot")
    private String contentSnapshot;

    @TableField("like_count_snapshot")
    private Integer likeCountSnapshot;

    @TableField("reply_count_snapshot")
    private Integer replyCountSnapshot;

    private Integer status;

    @TableField("draft_question")
    private String draftQuestion;

    @TableField("draft_answer")
    private String draftAnswer;

    @TableField("draft_context")
    private String draftContext;

    @TableField("draft_category")
    private String draftCategory;

    @TableField("review_admin_id")
    private Long reviewAdminId;

    @TableField("review_remark")
    private String reviewRemark;

    @TableField("imported_knowledge_id")
    private Long importedKnowledgeId;
}
