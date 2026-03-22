package com.yule.admin.service.runner;

import com.yule.admin.common.PageResult;
import com.yule.admin.dto.runner.admin.RunnerPunishRequestDTO;
import com.yule.admin.dto.runner.admin.RunnerRejectRequestDTO;
import com.yule.admin.dto.runner.admin.RunnerUpdateRequestDTO;
import com.yule.admin.security.AdminSession;
import java.util.List;
import java.util.Map;

public interface RunnerAdminService {

    PageResult<Map<String, Object>> applyList(AdminSession session, Integer status, String keyword, Long schoolId, int pageNum, int pageSize);

    Map<String, Object> applyDetail(AdminSession session, Long id);

    void approve(AdminSession session, Long id, String requestUri);

    void reject(AdminSession session, Long id, RunnerRejectRequestDTO body, String requestUri);

    PageResult<Map<String, Object>> runnerList(AdminSession session, String keyword, Integer status, Long schoolId, Long campusId, int pageNum, int pageSize);

    List<Map<String, Object>> campusOptions(AdminSession session);

    Map<String, Object> runnerDetail(AdminSession session, Long id);

    void updateRunner(AdminSession session, Long id, RunnerUpdateRequestDTO body, String requestUri);

    void updateServiceStatus(AdminSession session, Long id, Integer serviceStatus, String requestUri);

    void punish(AdminSession session, Long id, RunnerPunishRequestDTO body, String requestUri);
}
