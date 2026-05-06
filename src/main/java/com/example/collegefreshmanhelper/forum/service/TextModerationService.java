package com.example.collegefreshmanhelper.forum.service;

import com.example.collegefreshmanhelper.forum.vo.TextModerationResult;

/**
 * 文本审核服务。
 *
 * <p>负责对帖子标题与正文进行统一审核，并返回可直接映射到帖子状态的审核结论。
 */
public interface TextModerationService {

    /**
     * 当前文本审核能力是否可用。
     */
    boolean isAvailable();

    /**
     * 审核帖子标题与正文。
     *
     * @param title 帖子标题
     * @param content 帖子正文
     * @return 审核结论，调用方再根据结论决定帖子状态流转
     */
    TextModerationResult moderatePost(String title, String content);
}
