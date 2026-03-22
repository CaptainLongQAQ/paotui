package com.yule.admin.service.finance;

import com.yule.admin.common.PageResult;
import com.yule.admin.dto.finance.admin.FinanceApplyRefundRequestDTO;
import com.yule.admin.dto.finance.admin.FinanceRejectWithdrawRequestDTO;
import com.yule.admin.security.AdminSession;
import java.util.Map;

public interface FinanceAdminService {

    PageResult<Map<String, Object>> payments(AdminSession session, String keyword, Integer status, Long schoolId, int pageNum, int pageSize);

    PageResult<Map<String, Object>> refunds(AdminSession session, String keyword, Integer status, Long schoolId, int pageNum, int pageSize);

    void applyRefund(AdminSession session, FinanceApplyRefundRequestDTO body, String requestUri);

    PageResult<Map<String, Object>> runnerIncomes(AdminSession session, String keyword, Long schoolId, int pageNum, int pageSize);

    PageResult<Map<String, Object>> withdraws(AdminSession session, Integer status, String keyword, Long schoolId, int pageNum, int pageSize);

    void approveWithdraw(AdminSession session, Long id, String requestUri);

    void rejectWithdraw(AdminSession session, Long id, FinanceRejectWithdrawRequestDTO body, String requestUri);
}

