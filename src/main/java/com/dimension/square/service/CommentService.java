package com.dimension.square.service;

import com.dimension.square.common.PageResult;
import com.dimension.square.dto.CommentCreateReq;
import com.dimension.square.vo.CommentVO;
import com.dimension.square.vo.TagStatVO;

import java.util.List;

public interface CommentService {

    /**
     * 评论列表（两层嵌套：根评论 + 一层回复）
     * @param sort latest=最新（默认）, hot=最热
     */
    PageResult<CommentVO> list(String targetType, Long targetId, String sort, Integer page, Integer size);

    /** 发表评论（根评论或回复），返回完整 VO */
    CommentVO create(Long userId, CommentCreateReq req);

    /** 删除评论（用户只能删自己的；有回复的保留占位） */
    void delete(Long userId, Long commentId);

    /** 梗评分布统计 */
    List<TagStatVO> tagStats(String targetType, Long targetId);
}
