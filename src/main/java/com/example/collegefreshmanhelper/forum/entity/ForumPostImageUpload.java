package com.example.collegefreshmanhelper.forum.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.collegefreshmanhelper.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@TableName("forum_post_image_upload")
@EqualsAndHashCode(callSuper = true)
public class ForumPostImageUpload extends BaseEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("image_url")
    private String imageUrl;

    @TableField("object_key")
    private String objectKey;

    @TableField("content_type")
    private String contentType;

    @TableField("file_size")
    private Long fileSize;

    private Integer width;

    private Integer height;

    /**
     * 0=临时待绑定，1=已绑定正式帖子，2=已手动删除或自动清理。
     */
    private Integer status;

    @TableField("bound_post_id")
    private Long boundPostId;

    @TableField("expire_at")
    private LocalDateTime expireAt;
}
