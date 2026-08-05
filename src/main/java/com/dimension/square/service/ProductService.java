package com.dimension.square.service;

import com.dimension.square.common.PageResult;
import com.dimension.square.vo.ProductVO;

public interface ProductService {

    /**
     * 商品列表
     *
     * @param keyword     搜索关键词
     * @param category    分类 Tab
     * @param ipNames     IP 名称列表（逗号分隔，多选或关系）
     * @param types       商品类型列表（逗号分隔，多选或关系）
     * @param stockStatus 库存状态
     * @param isLimited   是否限定
     * @param storeId     商家 ID
     * @param sort        排序
     * @param page        页码
     * @param size        每页条数
     * @return 分页结果
     */
    PageResult<ProductVO> list(String keyword, String category, String ipNames, String types,
                                String stockStatus, Boolean isLimited, Long storeId, String sort,
                                Integer page, Integer size);

    ProductVO detail(Long id, Long userId);
}
