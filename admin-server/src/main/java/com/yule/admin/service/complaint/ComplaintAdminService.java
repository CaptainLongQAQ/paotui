package com.yule.admin.service.complaint;

import com.yule.admin.common.PageResult;
import com.yule.admin.dto.complaint.admin.ComplaintHandleRequestDTO;
import com.yule.admin.dto.complaint.admin.ComplaintLogRequestDTO;
import com.yule.admin.security.AdminSession;
import java.util.Map;

public interface ComplaintAdminService {

    PageResult<Map<String, Object>> list(AdminSession session, Integer status, String keyword, Long schoolId, int pageNum, int pageSize);

    Map<String, Object> detail(AdminSession session, Long id);

    void handle(AdminSession session, Long id, ComplaintHandleRequestDTO body, String requestUri);

    void addLog(AdminSession session, Long id, ComplaintLogRequestDTO body, String requestUri);
}

