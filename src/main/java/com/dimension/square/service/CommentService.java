package com.dimension.square.service;

import com.dimension.square.common.PageResult;
import com.dimension.square.dto.CommentCreateReq;
import com.dimension.square.vo.CommentVO;

public interface CommentService {

    PageResult<CommentVO> list(String targetType, Long targetId, Integer page, Integer size);

    CommentVO create(Long userId, CommentCreateReq req);
}
