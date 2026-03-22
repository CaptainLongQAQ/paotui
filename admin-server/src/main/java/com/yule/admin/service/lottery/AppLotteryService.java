package com.yule.admin.service.lottery;

import com.yule.admin.dto.lottery.app.AppLotteryDrawRequestDTO;
import com.yule.admin.security.AppSession;
import java.util.List;
import java.util.Map;

public interface AppLotteryService {

    List<Map<String, Object>> activities(AppSession session);

    Map<String, Object> activityDetail(AppSession session, Long id);

    Map<String, Object> draw(AppSession session, AppLotteryDrawRequestDTO body);

    List<Map<String, Object>> myRecords(AppSession session);

    List<Map<String, Object>> myWins(AppSession session);
}

