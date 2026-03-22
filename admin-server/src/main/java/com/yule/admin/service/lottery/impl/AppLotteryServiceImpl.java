package com.yule.admin.service.lottery.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.dto.lottery.app.AppLotteryDrawRequestDTO;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AppSession;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.service.lottery.AppLotteryService;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AppLotteryServiceImpl implements AppLotteryService {

    private final LegacyStoreMapper mapper;
    private final PointLotteryService pointLotteryService;

    public AppLotteryServiceImpl(LegacyStoreMapper mapper, PointLotteryService pointLotteryService) {
        this.mapper = mapper;
        this.pointLotteryService = pointLotteryService;
    }

    @Override
    public List<Map<String, Object>> activities(AppSession session) {
        requireSchoolCampusSelected(session);
        return pointLotteryService.listAvailableActivities(currentSchoolId(session), currentCampusId(session));
    }

    @Override
    public Map<String, Object> activityDetail(AppSession session, Long id) {
        requireSchoolCampusSelected(session);
        return pointLotteryService.activityDetail(id, currentSchoolId(session), currentCampusId(session));
    }

    @Override
    public Map<String, Object> draw(AppSession session, AppLotteryDrawRequestDTO body) {
        requireSchoolCampusSelected(session);
        if (body == null || body.getActivityId() == null) {
            throw new BizException("活动ID不能为空");
        }
        return pointLotteryService.draw(
            session.userId(),
            currentSchoolId(session),
            currentCampusId(session),
            body.getActivityId(),
            body.getRequestId()
        );
    }

    @Override
    public List<Map<String, Object>> myRecords(AppSession session) {
        requireSchoolCampusSelected(session);
        return pointLotteryService.listMyDrawRecords(session.userId(), currentSchoolId(session), currentCampusId(session));
    }

    @Override
    public List<Map<String, Object>> myWins(AppSession session) {
        requireSchoolCampusSelected(session);
        return pointLotteryService.listMyWinRecords(session.userId(), currentSchoolId(session), currentCampusId(session));
    }

    private Long currentCampusId(AppSession session) {
        Map<String, Object> user = mapper.getById("usr_user", session.userId(), "用户");
        return mapper.toLong(user.get("campusId"));
    }

    private Long currentSchoolId(AppSession session) {
        if (session.schoolId() != null) {
            return session.schoolId();
        }
        Long campusId = currentCampusId(session);
        if (campusId == null) {
            return null;
        }
        return mapper.schoolIdByCampusId(campusId);
    }

    private void requireSchoolCampusSelected(AppSession session) {
        Long schoolId = currentSchoolId(session);
        Long campusId = currentCampusId(session);
        if (schoolId == null || campusId == null) {
            throw new BizException(409, "请先选择学校和校区");
        }
    }
}

