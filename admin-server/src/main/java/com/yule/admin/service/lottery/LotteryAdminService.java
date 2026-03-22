package com.yule.admin.service.lottery;

import com.yule.admin.dto.lottery.admin.LotteryManualAdjustRequestDTO;
import com.yule.admin.security.AdminSession;
import java.util.List;
import java.util.Map;

public interface LotteryAdminService {

    List<Map<String, Object>> activities(AdminSession session, String keyword, Integer status, Long schoolId, Long campusId);

    Map<String, Object> createActivity(AdminSession session, Map<String, Object> body, String requestUri);

    Map<String, Object> updateActivity(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deleteActivity(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> prizes(AdminSession session, Long activityId);

    Map<String, Object> createPrize(AdminSession session, Map<String, Object> body, String requestUri);

    Map<String, Object> updatePrize(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deletePrize(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> drawRecords(AdminSession session, Long activityId, Long userId);

    List<Map<String, Object>> pointLedgers(AdminSession session, Long userId, String bizType);

    Map<String, Object> manualAdjust(AdminSession session, LotteryManualAdjustRequestDTO body, String requestUri);

    Map<String, Object> rules();

    Map<String, Object> updateRules(AdminSession session, Map<String, Object> body, String requestUri);
}
