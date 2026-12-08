package com.crystal.vshop.common.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 统一分页结果（管理侧列表接口）
 * <p>
 * list 为当前页数据，total 为过滤条件命中总数——前端据此渲染分页条。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    /** 当前页数据 */
    private List<T> list;

    /** 命中总数 */
    private long total;

    /** 页码（1 起） */
    private long page;

    /** 每页条数 */
    private long size;

    /** 总页数 */
    public long pages() {
        return size <= 0 ? 0 : (total + size - 1) / size;
    }

}
