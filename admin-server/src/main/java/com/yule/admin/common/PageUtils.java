package com.yule.admin.common;

import java.util.Collections;
import java.util.List;

public final class PageUtils {

    private PageUtils() {
    }

    public static <T> PageResult<T> page(List<T> data, int pageNum, int pageSize) {
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = Math.max(pageSize, 1);
        int fromIndex = (safePageNum - 1) * safePageSize;
        if (fromIndex >= data.size()) {
            return new PageResult<>(data.size(), Collections.emptyList(), safePageNum, safePageSize);
        }
        int toIndex = Math.min(fromIndex + safePageSize, data.size());
        return new PageResult<>(data.size(), data.subList(fromIndex, toIndex), safePageNum, safePageSize);
    }
}
