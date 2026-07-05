package com.dimension.square.service;

import com.dimension.square.common.PageResult;
import com.dimension.square.vo.ProductVO;

public interface ProductService {

    /**
     * 商品列表
     *
     * @param keyword     搜索关键词
     * @param category    分类 Tab
     * @param ipName      IP 名称
     * @param type        商品类型
     * @param stockStatus 库存状态
     * @param isLimited   是否限定
     * @param storeId     商家 ID
     * @param minPrice    最低价格
     * @param maxPrice    最高价格
     * @param sort        排序
     * @param page        页码
     * @param size        每页条数
     * @return 分页结果
     */
    PageResult<ProductVO> list(String keyword, String category, String ipName, String type,
                                String stockStatus, Boolean isLimited, Long storeId,
                                java.math.BigDecimal minPrice, java.math.BigDecimal maxPrice,
                                String sort, Integer page, Integer size);

    ProductVO detail(Long id, Long userId);

    void favorite(Long id, Long userId);
}
