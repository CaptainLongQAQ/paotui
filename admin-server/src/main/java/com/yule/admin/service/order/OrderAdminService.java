package com.yule.admin.service.order;

import com.yule.admin.common.PageResult;
import com.yule.admin.dto.order.admin.OrderAssignRequestDTO;
import com.yule.admin.dto.order.admin.OrderCancelRequestDTO;
import com.yule.admin.dto.order.admin.OrderExceptionRequestDTO;
import com.yule.admin.security.AdminSession;
import java.util.List;
import java.util.Map;

public interface OrderAdminService {

    PageResult<Map<String, Object>> list(AdminSession session,
                                         String orderNo,
                                         String userPhone,
                                         String runnerPhone,
                                         String serviceType,
                                         String orderStatus,
                                         Integer payStatus,
                                         Long schoolId,
                                         int pageNum,
                                         int pageSize);

    Map<String, Object> detail(AdminSession session, Long id);

    void assign(AdminSession session, Long id, OrderAssignRequestDTO body, String requestUri);

    void cancel(AdminSession session, Long id, OrderCancelRequestDTO body, String requestUri);

    void markException(AdminSession session, Long id, OrderExceptionRequestDTO body, String requestUri);

    List<Map<String, Object>> logs(AdminSession session, Long id);

    List<Map<String, Object>> export(AdminSession session, String orderStatus, Integer payStatus, Long schoolId);
}

