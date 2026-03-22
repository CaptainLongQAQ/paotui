package com.yule.admin.service.point.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AppSession;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.service.point.AppPointService;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AppPointServiceImpl implements AppPointService {

    private final LegacyStoreMapper mapper;
    private final PointLotteryService pointLotteryService;

    public AppPointServiceImpl(LegacyStoreMapper mapper, PointLotteryService pointLotteryService) {
        this.mapper = mapper;
        this.pointLotteryService = pointLotteryService;
    }

    @Override
    public Map<String, Object> overview(AppSession session) {
        requireSchoolCampusSelected(session);
        return pointLotteryService.overview(session.userId(), currentSchoolId(session), currentCampusId(session));
    }

    @Override
    public List<Map<String, Object>> records(AppSession session, int pageNum, int pageSize) {
        requireSchoolCampusSelected(session);
        List<Map<String, Object>> all = pointLotteryService.listPointRecords(session.userId(), currentSchoolId(session), currentCampusId(session));
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = Math.max(pageSize, 1);
        int from = Math.min((safePageNum - 1) * safePageSize, all.size());
        int to = Math.min(from + safePageSize, all.size());
        return all.subList(from, to);
    }

    @Override
    public Map<String, Object> signInStatus(AppSession session) {
        requireSchoolCampusSelected(session);
        return pointLotteryService.signInStatus(session.userId(), currentSchoolId(session), currentCampusId(session));
    }

    @Override
    public Map<String, Object> signIn(AppSession session) {
        requireSchoolCampusSelected(session);
        return pointLotteryService.signIn(session.userId(), currentSchoolId(session), currentCampusId(session));
    }

    @Override
    public List<Map<String, Object>> signInRecords(AppSession session, int limit) {
        requireSchoolCampusSelected(session);
        return pointLotteryService.listSignInRecords(session.userId(), currentSchoolId(session), currentCampusId(session), limit);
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
        if (currentSchoolId(session) == null || currentCampusId(session) == null) {
            throw new BizException(409, "请先选择学校和校区");
        }
    }
}

