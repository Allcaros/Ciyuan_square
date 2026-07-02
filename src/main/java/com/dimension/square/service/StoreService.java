package com.dimension.square.service;

import com.dimension.square.common.PageResult;
import com.dimension.square.vo.StoreVO;

public interface StoreService {

    /**
     * 商家列表（支持关键字、IP、楼层、排序、快捷入口筛选）
     */
    PageResult<StoreVO> list(String keyword, String ipTag, String floor,
                             String sort, String entry, Integer page, Integer size);

    /**
     * 商家详情
     */
    StoreVO detail(Long id);
}
