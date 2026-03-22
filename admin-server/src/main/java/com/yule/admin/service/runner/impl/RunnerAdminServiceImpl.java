package com.yule.admin.service.runner.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.common.PageResult;
import com.yule.admin.common.PageUtils;
import com.yule.admin.dto.runner.admin.RunnerPunishRequestDTO;
import com.yule.admin.dto.runner.admin.RunnerRejectRequestDTO;
import com.yule.admin.dto.runner.admin.RunnerUpdateRequestDTO;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.runner.RunnerAdminService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class RunnerAdminServiceImpl implements RunnerAdminService {

    private final LegacyStoreMapper mapper;

    public RunnerAdminServiceImpl(LegacyStoreMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public PageResult<Map<String, Object>> applyList(AdminSession session, Integer status, String keyword, Long schoolId, int pageNum, int pageSize) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listRunnerApplies().stream()
            .filter(item -> campusScope.contains(mapper.toLong(item.get("campusId"))))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("status")), status))
            .filter(item -> mapper.containsText(item.get("realName"), keyword)
                || mapper.containsText(item.get("phone"), keyword)
                || mapper.containsText(item.get("studentNo"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .map(this::enrichSchoolCampus)
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public Map<String, Object> applyDetail(AdminSession session, Long id) {
        Map<String, Object> apply = mapper.getById("usr_runner_apply", id, "跑腿员申请");
        requireCampusScope(session, apply.get("campusId"), "无权查看该申请");
        Map<String, Object> result = enrichSchoolCampus(apply);
        result.put("userInfo", mapper.listUsers().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(apply.get("userId"))))
            .findFirst()
            .orElse(null));
        return result;
    }

    @Override
    public void approve(AdminSession session, Long id, String requestUri) {
        Map<String, Object> apply = mapper.getById("usr_runner_apply", id, "跑腿员申请");
        requireCampusScope(session, apply.get("campusId"), "无权审核该申请");
        apply.put("status", 1);
        apply.put("auditAdminId", session.adminId());
        apply.put("auditTime", LocalDateTime.now());
        apply.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_runner_apply", id, apply);
        Long userId = mapper.toLong(apply.get("userId"));
        boolean exists = mapper.listRunners().stream().anyMatch(item -> Objects.equals(mapper.toLong(item.get("userId")), userId));
        if (!exists) {
            Map<String, Object> runner = mapper.insertRecord("usr_runner_profile", mapper.record(
                "userId", userId,
                "runnerNo", mapper.nextCode("R"),
                "campusId", apply.get("campusId"),
                "serviceStatus", 1,
                "authStatus", 1,
                "creditScore", 100,
                "totalOrderCount", 0,
                "totalIncome", 0.0,
                "goodRatingRate", 100.0,
                "avgRating", 5.0,
                "maxProcessingCount", 3,
                "lastActiveTime", LocalDateTime.now(),
                "status", 1,
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now(),
                "deleted", 0
            ));
            mapper.insertRecord("usr_runner_account", mapper.record(
                "runnerId", runner.get("id"),
                "availableBalance", 0.0,
                "frozenBalance", 0.0,
                "totalIncome", 0.0,
                "totalWithdraw", 0.0,
                "status", 1,
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now()
            ));
        }
        mapper.addOperLog(session.adminId(), "跑腿员管理", "APPROVE_RUNNER", requestUri, id);
    }

    @Override
    public void reject(AdminSession session, Long id, RunnerRejectRequestDTO body, String requestUri) {
        Map<String, Object> apply = mapper.getById("usr_runner_apply", id, "跑腿员申请");
        requireCampusScope(session, apply.get("campusId"), "无权审核该申请");
        apply.put("status", 2);
        apply.put("rejectReason", body == null ? null : body.getRejectReason());
        apply.put("auditAdminId", session.adminId());
        apply.put("auditTime", LocalDateTime.now());
        apply.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_runner_apply", id, apply);
        mapper.addOperLog(session.adminId(), "跑腿员管理", "REJECT_RUNNER", requestUri, body == null ? null : body.getRejectReason());
    }

    @Override
    public PageResult<Map<String, Object>> runnerList(AdminSession session, String keyword, Integer status, Long schoolId, Long campusId, int pageNum, int pageSize) {
        Set<Long> campusScope = resolveCampusScope(session, schoolId);
        List<Map<String, Object>> records = mapper.listRunners().stream()
            .filter(item -> campusScope.contains(mapper.toLong(item.get("campusId"))))
            .filter(item -> campusId == null || Objects.equals(mapper.toLong(item.get("campusId")), campusId))
            .filter(item -> status == null || Objects.equals(mapper.toInt(item.get("status")), status))
            .map(item -> {
                Map<String, Object> result = enrichSchoolCampus(item);
                Map<String, Object> user = mapper.listUsers().stream().filter(userItem -> Objects.equals(mapper.toLong(userItem.get("id")), mapper.toLong(item.get("userId")))).findFirst().orElse(null);
                if (user != null) {
                    result.put("nickname", user.get("nickname"));
                    result.put("phone", user.get("phone"));
                }
                return result;
            })
            .filter(item -> mapper.containsText(item.get("runnerNo"), keyword)
                || mapper.containsText(item.get("nickname"), keyword)
                || mapper.containsText(item.get("phone"), keyword))
            .sorted((a, b) -> String.valueOf(b.get("createdTime")).compareTo(String.valueOf(a.get("createdTime"))))
            .collect(Collectors.toList());
        return PageUtils.page(records, pageNum, pageSize);
    }

    @Override
    public List<Map<String, Object>> campusOptions(AdminSession session) {
        Set<Long> campusScope = resolveCampusScope(session, session.superAdmin() ? null : session.schoolId());
        return mapper.listCampuses().stream()
            .filter(item -> campusScope.contains(mapper.toLong(item.get("id"))))
            .map(item -> {
                Map<String, Object> result = mapper.cloneRecord(item);
                Long schoolId = mapper.toLong(item.get("schoolId"));
                Map<String, Object> school = mapper.schoolById(schoolId);
                result.put("schoolName", school == null ? null : school.get("schoolName"));
                return result;
            })
            .collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> runnerDetail(AdminSession session, Long id) {
        Map<String, Object> runner = mapper.getById("usr_runner_profile", id, "跑腿员");
        requireCampusScope(session, runner.get("campusId"), "无权查看该跑腿员");
        Map<String, Object> result = enrichSchoolCampus(runner);
        result.put("userInfo", mapper.listUsers().stream().filter(item -> Objects.equals(mapper.toLong(item.get("id")), mapper.toLong(runner.get("userId")))).findFirst().orElse(null));
        result.put("accountInfo", mapper.listRunnerAccounts().stream().filter(item -> Objects.equals(mapper.toLong(item.get("runnerId")), id)).findFirst().orElse(null));
        result.put("withdrawRecords", mapper.listWithdraws().stream().filter(item -> Objects.equals(mapper.toLong(item.get("runnerId")), id)).toList());
        result.put("punishments", mapper.listRunnerPunishments().stream().filter(item -> Objects.equals(mapper.toLong(item.get("runnerId")), id)).toList());
        return result;
    }

    @Override
    public void updateRunner(AdminSession session, Long id, RunnerUpdateRequestDTO body, String requestUri) {
        if (body == null) {
            throw new BizException(400, "请求参数不能为空");
        }
        Map<String, Object> runner = mapper.getById("usr_runner_profile", id, "跑腿员");
        requireCampusScope(session, runner.get("campusId"), "无权操作该跑腿员");

        Long targetSchoolId = body.getSchoolId();
        Long targetCampusId = body.getCampusId();
        if (targetSchoolId != null && mapper.schoolById(targetSchoolId) == null) {
            throw new BizException(400, "学校不存在");
        }
        if (targetSchoolId != null && targetCampusId == null) {
            throw new BizException(400, "请选择校区");
        }
        if (targetCampusId != null) {
            Map<String, Object> campus = mapper.listCampuses().stream()
                .filter(item -> Objects.equals(mapper.toLong(item.get("id")), targetCampusId))
                .findFirst()
                .orElse(null);
            if (campus == null) {
                throw new BizException(400, "校区不存在");
            }
            Long campusSchoolId = mapper.toLong(campus.get("schoolId"));
            if (targetSchoolId != null && !Objects.equals(targetSchoolId, campusSchoolId)) {
                throw new BizException(400, "所选校区不属于所选学校");
            }
            if (!session.superAdmin()) {
                if (session.schoolId() == null || !mapper.campusBelongsSchool(targetCampusId, session.schoolId())) {
                    throw new BizException(403, "无权调整到其他学校或校区");
                }
            }
            targetSchoolId = campusSchoolId;
        }

        if (body.getStatus() != null && body.getStatus() != 0 && body.getStatus() != 1) {
            throw new BizException(400, "账号状态参数不合法");
        }
        if (body.getServiceStatus() != null && body.getServiceStatus() != 0 && body.getServiceStatus() != 1) {
            throw new BizException(400, "接单状态参数不合法");
        }
        if (body.getCreditScore() != null && body.getCreditScore() < 0) {
            throw new BizException(400, "信用分不能小于0");
        }
        if (body.getMaxProcessingCount() != null && body.getMaxProcessingCount() < 1) {
            throw new BizException(400, "最大处理中单量不能小于1");
        }
        String phone = body.getPhone() == null ? null : body.getPhone().trim();
        if (phone != null && !phone.isEmpty() && !phone.matches("^1\\d{10}$")) {
            throw new BizException(400, "手机号格式不正确");
        }

        Long userId = mapper.toLong(runner.get("userId"));
        Map<String, Object> user = mapper.listUsers().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), userId))
            .findFirst()
            .orElse(null);
        if (user == null) {
            throw new BizException(400, "跑腿员关联用户不存在");
        }

        if (body.getNickname() != null) {
            user.put("nickname", body.getNickname().trim());
        }
        if (phone != null && !phone.isEmpty()) {
            user.put("phone", phone);
        }
        if (targetCampusId != null) {
            user.put("campusId", targetCampusId);
        }
        user.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_user", userId, user);

        if (body.getStatus() != null) {
            runner.put("status", body.getStatus());
        }
        if (body.getServiceStatus() != null) {
            runner.put("serviceStatus", body.getServiceStatus());
        }
        if (body.getStatus() != null && body.getStatus() == 0) {
            runner.put("serviceStatus", 0);
        }
        if (body.getCreditScore() != null) {
            runner.put("creditScore", body.getCreditScore());
        }
        if (body.getMaxProcessingCount() != null) {
            runner.put("maxProcessingCount", body.getMaxProcessingCount());
        }
        if (targetCampusId != null) {
            runner.put("campusId", targetCampusId);
        }
        runner.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_runner_profile", id, runner);

        mapper.addOperLog(session.adminId(), "跑腿员管理", "UPDATE_RUNNER_INFO", requestUri, body);
    }

    @Override
    public void updateServiceStatus(AdminSession session, Long id, Integer serviceStatus, String requestUri) {
        Map<String, Object> runner = mapper.getById("usr_runner_profile", id, "跑腿员");
        requireCampusScope(session, runner.get("campusId"), "无权操作该跑腿员");
        runner.put("serviceStatus", serviceStatus);
        runner.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_runner_profile", id, runner);
        mapper.addOperLog(session.adminId(), "跑腿员管理", "UPDATE_RUNNER_STATUS", requestUri, serviceStatus);
    }

    @Override
    public void punish(AdminSession session, Long id, RunnerPunishRequestDTO body, String requestUri) {
        Map<String, Object> runner = mapper.getById("usr_runner_profile", id, "跑腿员");
        requireCampusScope(session, runner.get("campusId"), "无权操作该跑腿员");
        mapper.insertRecord("usr_runner_punish", mapper.record(
            "runnerId", id,
            "punishType", body == null ? null : body.getPunishType(),
            "scoreDelta", body == null ? 0 : body.getScoreDelta(),
            "amount", body == null ? 0D : body.getAmount(),
            "remark", body == null ? null : body.getRemark(),
            "createdTime", LocalDateTime.now()
        ));
        int scoreDelta = body == null || body.getScoreDelta() == null ? 0 : body.getScoreDelta();
        runner.put("creditScore", Math.max(0, mapper.toInt(runner.get("creditScore")) - scoreDelta));
        if (body != null && "封禁".equals(body.getPunishType())) {
            runner.put("status", 0);
            runner.put("serviceStatus", 0);
        }
        runner.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("usr_runner_profile", id, runner);
        mapper.addOperLog(session.adminId(), "跑腿员管理", "PUNISH_RUNNER", requestUri, body == null ? null : body.getRemark());
    }

    private Set<Long> resolveCampusScope(AdminSession session, Long schoolId) {
        if (session.superAdmin()) {
            if (schoolId == null) {
                return mapper.listCampuses().stream().map(item -> mapper.toLong(item.get("id"))).collect(Collectors.toSet());
            }
            if (mapper.schoolById(schoolId) == null) {
                throw new BizException(400, "学校不存在");
            }
            return mapper.campusIdsBySchoolId(schoolId).stream().collect(Collectors.toSet());
        }
        if (session.schoolId() == null) {
            return Set.of();
        }
        return mapper.campusIdsBySchoolId(session.schoolId()).stream().collect(Collectors.toSet());
    }

    private void requireCampusScope(AdminSession session, Object campusIdValue, String message) {
        Long campusId = mapper.toLong(campusIdValue);
        if (session.superAdmin()) {
            return;
        }
        if (campusId == null || session.schoolId() == null || !mapper.campusBelongsSchool(campusId, session.schoolId())) {
            throw new BizException(403, message);
        }
    }

    private Map<String, Object> enrichSchoolCampus(Map<String, Object> source) {
        Map<String, Object> data = mapper.cloneRecord(source);
        Long campusId = mapper.toLong(data.get("campusId"));
        if (campusId == null) {
            return data;
        }
        Map<String, Object> campus = mapper.listCampuses().stream()
            .filter(item -> Objects.equals(mapper.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        if (campus == null) {
            return data;
        }
        data.put("campusName", campus.get("campusName"));
        Long schoolId = mapper.toLong(campus.get("schoolId"));
        data.put("schoolId", schoolId);
        Map<String, Object> school = mapper.schoolById(schoolId);
        if (school != null) {
            data.put("schoolName", school.get("schoolName"));
            data.put("schoolCode", school.get("schoolCode"));
        }
        return data;
    }
}
