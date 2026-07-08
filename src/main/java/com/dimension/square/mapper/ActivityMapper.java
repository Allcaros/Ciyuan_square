package com.dimension.square.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dimension.square.entity.Activity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ActivityMapper extends BaseMapper<Activity> {

    /**
     * 报名计数原子增减（并发安全）
     * @param id 活动 ID
     * @param delta 增量（+1 报名 / -1 取消）
     */
    @Update("UPDATE activity SET signup_count = signup_count + #{delta} WHERE id = #{id} AND deleted = 0")
    int updateSignupCount(@Param("id") Long id, @Param("delta") int delta);
}
