package com.yule.admin.common;

import java.util.List;

public record PageResult<T>(long total, List<T> records, int pageNum, int pageSize) {
}
