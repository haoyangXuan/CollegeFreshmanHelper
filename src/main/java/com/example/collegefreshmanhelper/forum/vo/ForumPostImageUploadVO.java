package com.example.collegefreshmanhelper.forum.vo;

import lombok.Data;

@Data
public class ForumPostImageUploadVO {

    private Long uploadId;

    private String imageUrl;

    private String contentType;

    private Long fileSize;

    private Integer width;

    private Integer height;
}
