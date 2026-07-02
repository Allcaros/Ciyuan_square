package com.dimension.square.service.impl;

import com.dimension.square.common.PageResult;
import com.dimension.square.dto.OrderCreateReq;
import com.dimension.square.service.OrderService;
import com.dimension.square.vo.OrderVO;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class OrderServiceImpl implements OrderService {

    @Override
    public OrderVO create(Long userId, OrderCreateReq req) {
        OrderVO vo = new OrderVO();
        vo.setId(1L);
        vo.setUserId(userId);
        vo.setProductId(req.getProductId());
        vo.setProductName("Mock 商品");
        vo.setQuantity(req.getQuantity() == null ? 1 : req.getQuantity());
        vo.setAmount(BigDecimal.ZERO);
        vo.setStatus("PENDING");
        vo.setCreatedAt(LocalDateTime.now());
        return vo;
    }

    @Override
    public PageResult<OrderVO> list(Long userId, Integer page, Integer size) {
        return PageResult.empty();
    }
}
