package com.example.collegefreshmanhelper.admin.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台举报单展示对象。
 */
@Data
public class AdminReportVO {

    private Long id;
    private Long reporterUserId;
    private String reporterNickname;
    private Integer targetType;
    private Long targetId;
    private Long targetPostId;
    private Long targetUserId;
    private String targetUserNickname;
    private String targetTitleSnapshot;
    private String targetContentSnapshot;
    private Integer targetStatus;
    private Integer targetVisibility;
    private Integer targetDeleted;
    private Integer reasonType;
    private String reasonDetail;
    private Integer status;
    private Integer handleAction;
    private Long handlerAdminId;
    private String handlerAdminNickname;
    private String handleRemark;
    private LocalDateTime handledAt;
    private LocalDateTime createdAt;
}
