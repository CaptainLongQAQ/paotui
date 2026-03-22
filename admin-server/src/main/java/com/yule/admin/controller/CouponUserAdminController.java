package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import com.yule.admin.service.coupon.CouponUserAdminService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/coupon-users")
public class CouponUserAdminController extends BaseAdminController {

    private final CouponUserAdminService couponUserAdminService;

    public CouponUserAdminController(CouponUserAdminService couponUserAdminService) {
        this.couponUserAdminService = couponUserAdminService;
    }

    @GetMapping
    public ApiResponse<PageResult<Map<String, Object>>> list(@RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) String couponType,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(defaultValue = "1") int pageNum,
                                                             @RequestParam(defaultValue = "10") int pageSize) {
        return ApiResponse.success(couponUserAdminService.list(keyword, couponType, status, pageNum, pageSize));
    }

    @GetMapping("/export")
    public ApiResponse<List<Map<String, Object>>> export(@RequestParam(required = false) String keyword,
                                                         @RequestParam(required = false) String couponType,
                                                         @RequestParam(required = false) Integer status) {
        return ApiResponse.success(couponUserAdminService.export(keyword, couponType, status));
    }
}
