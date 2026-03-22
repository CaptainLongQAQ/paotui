package com.yule.admin.service.coupon;

import com.yule.admin.common.PageResult;
import java.util.List;
import java.util.Map;

public interface CouponUserAdminService {

    PageResult<Map<String, Object>> list(String keyword, String couponType, Integer status, int pageNum, int pageSize);

    List<Map<String, Object>> export(String keyword, String couponType, Integer status);
}
