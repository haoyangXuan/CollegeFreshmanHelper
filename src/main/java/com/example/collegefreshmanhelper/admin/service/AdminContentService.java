package com.example.collegefreshmanhelper.admin.service;

import com.example.collegefreshmanhelper.admin.vo.AdminPostVO;
import com.example.collegefreshmanhelper.admin.vo.AdminReplyVO;
import com.example.collegefreshmanhelper.common.model.PageResult;
import com.example.collegefreshmanhelper.forum.entity.ForumPost;
import com.example.collegefreshmanhelper.forum.entity.ForumReply;

public interface AdminContentService {

    /**
     * 分页查看后台帖子列表。
     */
    PageResult<AdminPostVO> pagePosts(long pageNum, long pageSize, String keyword, Integer status, Integer visibility, Long userId);

    /**
     * 分页查看后台评论列表。
     */
    PageResult<AdminReplyVO> pageReplies(long pageNum, long pageSize, String keyword, Long postId, Integer status, Integer visibility, Long userId);

    /**
     * 人工调整帖子可见性。
     */
    ForumPost updatePostVisibility(Long adminUserId, Long postId, boolean visible, String reason);

    /**
     * 管理员逻辑删除帖子。
     */
    ForumPost deletePost(Long adminUserId, Long postId, String reason);

    /**
     * 审核通过帖子。
     */
    ForumPost approvePost(Long adminUserId, Long postId);

    /**
     * 驳回帖子并记录原因。
     */
    ForumPost rejectPost(Long adminUserId, Long postId, String reason);

    /**
     * 人工调整评论可见性。
     */
    ForumReply updateReplyVisibility(Long adminUserId, Long replyId, boolean visible, String reason);

    /**
     * 审核通过评论。
     */
    ForumReply approveReply(Long adminUserId, Long replyId);

    /**
     * 驳回评论并记录原因。
     */
    ForumReply rejectReply(Long adminUserId, Long replyId, String reason);

    /**
     * 管理员逻辑删除评论。
     */
    ForumReply deleteReply(Long adminUserId, Long replyId, String reason);
}
