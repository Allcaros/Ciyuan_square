package com.dimension.square.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dimension.square.entity.Product;
import java.util.List;
import org.apache.ibatis.annotations.Select;

public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 查询所有有效的商品分类 ID（去重）
     * 注：product 表无 type 列（I15），仅返回 category_id
     */
    @Select("SELECT DISTINCT category_id FROM product WHERE deleted = 0 AND category_id IS NOT NULL ORDER BY category_id")
    List<Long> selectDistinctCategoryIds();
}
