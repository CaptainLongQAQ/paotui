package com.yule.admin.service.user;

import com.yule.admin.common.PageResult;
import com.yule.admin.security.AdminSession;
import java.util.Map;

public interface UserAdminService {

    PageResult<Map<String, Object>> list(AdminSession session,
                                         String keyword,
                                         Integer status,
                                         Long schoolId,
                                         int pageNum,
                                         int pageSize);

    Map<String, Object> detail(AdminSession session, Long id);

    void updateStatus(AdminSession session, Long id, Integer status, String requestUri);

    void blacklist(AdminSession session, Long id, Integer blacklisted, String requestUri);
}

