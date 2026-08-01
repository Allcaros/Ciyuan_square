package com.dimension.square.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dimension.square.entity.Store;
import java.util.List;
import org.apache.ibatis.annotations.Select;

public interface StoreMapper extends BaseMapper<Store> {

    /**
     * 查询所有有效楼层（去重，按 UG/LG/F1/F2 排序）
     */
    @Select("SELECT DISTINCT floor FROM store WHERE deleted = 0 AND floor IS NOT NULL ORDER BY FIELD(floor, 'UG', 'LG', 'F1', 'F2')")
    List<String> selectDistinctFloors();
}
