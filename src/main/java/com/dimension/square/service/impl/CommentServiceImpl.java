package com.dimension.square.service.impl;

import com.dimension.square.common.PageResult;
import com.dimension.square.dto.CommentCreateReq;
import com.dimension.square.service.CommentService;
import com.dimension.square.vo.CommentVO;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class CommentServiceImpl implements CommentService {

    @Override
    public PageResult<CommentVO> list(String targetType, Long targetId, Integer page, Integer size) {
        return PageResult.empty();
    }

    @Override
    public CommentVO create(Long userId, CommentCreateReq req) {
        CommentVO vo = new CommentVO();
        vo.setId(1L);
        vo.setUserId(userId);
        vo.setTargetType(req.getTargetType());
        vo.setTargetId(req.getTargetId());
        vo.setContent(req.getContent());
        vo.setRating(req.getRating());
        vo.setCreatedAt(LocalDateTime.now());
        return vo;
    }
}
