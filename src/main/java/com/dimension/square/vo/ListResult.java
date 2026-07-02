package com.dimension.square.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 列表分页结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ListResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<T> list;
    private Boolean hasMore;
    private Long total;

    public static <T> ListResult<T> of(List<T> list, Boolean hasMore, Long total) {
        return new ListResult<>(list, hasMore, total);
    }

}
