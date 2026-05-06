package com.example.collegefreshmanhelper.report.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.collegefreshmanhelper.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 举报单实体。
 *
 * <p>该表用于沉淀一次用户举报动作的完整快照，避免内容后续被修改或删除后，
 * 管理员无法还原举报现场。
 */
@Data
@TableName("content_report")
@EqualsAndHashCode(callSuper = true)
public class ContentReport extends BaseEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("reporter_user_id")
    private Long reporterUserId;

    @TableField("target_type")
    private Integer targetType;

    @TableField("target_id")
    private Long targetId;

    @TableField("target_post_id")
    private Long targetPostId;

    @TableField("target_user_id")
    private Long targetUserId;

    @TableField("target_title_snapshot")
    private String targetTitleSnapshot;

    @TableField("target_content_snapshot")
    private String targetContentSnapshot;

    @TableField("reason_type")
    private Integer reasonType;

    @TableField("reason_detail")
    private String reasonDetail;

    private Integer status;

    @TableField("handle_action")
    private Integer handleAction;

    @TableField("handler_admin_id")
    private Long handlerAdminId;

    @TableField("handle_remark")
    private String handleRemark;

    @TableField("handled_at")
    private LocalDateTime handledAt;
}
