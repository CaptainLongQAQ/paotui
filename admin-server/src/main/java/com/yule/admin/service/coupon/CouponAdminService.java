package com.yule.admin.service.coupon;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.PageResult;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

public interface CouponAdminService {

    ApiResponse<PageResult<Map<String, Object>>> list(String keyword,
                                                      String couponType,
                                                      String status,
                                                      String validStart,
                                                      String validEnd,
                                                      String sortProp,
                                                      String sortOrder,
                                                      int pageNum,
                                                      int pageSize);

    ApiResponse<Map<String, Object>> checkName(String couponName, Long excludeId);

    ApiResponse<Map<String, Object>> detail(Long id);

    ApiResponse<Map<String, Object>> create(Map<String, Object> body, HttpServletRequest request);

    ApiResponse<Map<String, Object>> update(Long id, Map<String, Object> body, HttpServletRequest request);

    ApiResponse<Void> delete(Long id, String mode, HttpServletRequest request);

    ApiResponse<Map<String, Object>> batchDelete(Map<String, Object> body, HttpServletRequest request);

    ApiResponse<List<Map<String, Object>>> export(String keyword, String couponType, String status, String validStart, String validEnd);

    ApiResponse<Map<String, Object>> previewIssue(Long id, Map<String, Object> body);

    ApiResponse<Map<String, Object>> issue(Long id, Map<String, Object> body, HttpServletRequest request);

    ApiResponse<PageResult<Map<String, Object>>> issueLogs(Long templateId, String status, int pageNum, int pageSize);

    ApiResponse<Map<String, Object>> issueLogDetail(Long id);

    ApiResponse<Map<String, Object>> retryIssue(Long id, HttpServletRequest request);

    ApiResponse<List<Map<String, Object>>> searchUsers(String keyword, int limit);
}
