package com.dimension.square.service;

import com.dimension.square.common.PageResult;
import com.dimension.square.dto.OrderCreateReq;
import com.dimension.square.vo.OrderVO;

public interface OrderService {

    OrderVO create(Long userId, OrderCreateReq req);

    PageResult<OrderVO> list(Long userId, Integer page, Integer size);
}
