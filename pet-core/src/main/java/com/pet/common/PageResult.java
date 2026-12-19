package com.pet.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 字段说明：
 * - list：当前页数据列表
 * - total：总记录数
 * - page：当前页码（从1开始）
 * - size：每页大小
 * - pages：总页数
 *
 * 业务作用：统一分页查询的返回结构，所有需要分页的接口使用此类型。 与 MyBatis-Plus 的 IPage 互转，方便 Service 层分页查询。
 */
@Getter
@Setter
public class PageResult<T> {
    private List<T> list;
    private long total;
    private int page;
    private int size;
    private long pages;

    public PageResult() {}

    public PageResult(IPage<T> page) {
        this(page, page.getRecords());
    }

    /** 批量补充关联数据后，保留原查询的总数和页码。 */
    public PageResult(IPage<?> page, List<T> list) {
        this.list = list;
        this.total = page.getTotal();
        this.page = (int) page.getCurrent();
        this.size = (int) page.getSize();
        this.pages = page.getPages();
    }
}
