package com.example.collegefreshmanhelper.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("system_feature_switch")
public class SystemFeatureSwitch {

    @TableId(value = "feature_key", type = IdType.INPUT)
    private String featureKey;

    @TableField("enabled")
    private Integer enabled;

    @TableField("close_message")
    private String closeMessage;

    @TableField("updated_by_admin_id")
    private Long updatedByAdminId;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
