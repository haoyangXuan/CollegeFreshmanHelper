package com.example.collegefreshmanhelper.forum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class ForumPostCreateRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String content;

    @Size(max = 6, message = "单帖最多上传 6 张图片")
    private List<Long> imageUploadIds;

    private List<String> imageUrls;

    private String tags;
}
