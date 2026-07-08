package com.pay.open.admin.dto;

import lombok.Getter;
import java.util.List;

/**
 * 统一分页响应
 */
@Getter
public class PageResult<T> {
    private final long    total;
    private final int     page;
    private final int     pageSize;
    private final long    totalPages;
    private final List<T> records;

    private PageResult(long total, int page, int pageSize, List<T> records) {
        this.total      = total;
        this.page       = page;
        this.pageSize   = pageSize;
        this.totalPages = pageSize == 0 ? 0 : (long) Math.ceil((double) total / pageSize);
        this.records    = records;
    }

    public static <T> PageResult<T> of(long total, int page, int pageSize, List<T> records) {
        return new PageResult<>(total, page, pageSize, records);
    }
}
