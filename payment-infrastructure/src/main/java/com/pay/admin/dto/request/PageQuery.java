package com.pay.admin.dto.request;

import lombok.Data;

@Data
public class PageQuery {
    private int page     = 1;
    private int pageSize = 20;

    public int getOffset() {
        return (Math.max(page, 1) - 1) * pageSize;
    }
}
