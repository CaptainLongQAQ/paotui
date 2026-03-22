package com.yule.admin.service.config.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.mapper.common.LegacyStoreMapper;
import com.yule.admin.security.AdminSession;
import com.yule.admin.service.config.ConfigAdminService;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;

@Service
public class ConfigAdminServiceImpl implements ConfigAdminService {

    private final LegacyStoreMapper mapper;

    public ConfigAdminServiceImpl(LegacyStoreMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<Map<String, Object>> schools(AdminSession session) {
        return mapper.listSchools().stream()
            .filter(item -> session.superAdmin() || Objects.equals(mapper.toLong(item.get("id")), session.schoolId()))
            .map(mapper::cloneRecord)
            .toList();
    }

    @Override
    public void createSchool(AdminSession session, Map<String, Object> body, String requestUri) {
        requireSuperAdmin(session);
        String schoolCode = textOrDefault(body.get("schoolCode"), autoCode("SCH"));
        String schoolName = requiredText(body, "schoolName");
        validateSchoolUnique(schoolCode, schoolName, null);

        Map<String, Object> school = mapper.insertRecord("base_school", mapper.record(
            "schoolCode", schoolCode.toUpperCase(Locale.ROOT),
            "schoolName", schoolName,
            "status", body.getOrDefault("status", 1),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));

        String mainCampusName = textOrDefault(body.get("mainCampusName"), schoolName + "主校区");
        String mainCampusCode = textOrDefault(body.get("mainCampusCode"), schoolCode.toUpperCase(Locale.ROOT) + "_MAIN");
        mapper.insertRecord("base_campus", mapper.record(
            "schoolId", school.get("id"),
            "campusCode", mainCampusCode,
            "campusName", mainCampusName,
            "cityName", body.get("cityName"),
            "status", 1,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));

        mapper.addOperLog(session.adminId(), "基础配置", "CREATE_SCHOOL", requestUri, body);
    }

    @Override
    public void updateSchool(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        requireSuperAdmin(session);
        Map<String, Object> school = mapper.getById("base_school", id, "学校");
        String schoolCode = body.get("schoolCode") == null || String.valueOf(body.get("schoolCode")).isBlank()
            ? String.valueOf(school.get("schoolCode"))
            : String.valueOf(body.get("schoolCode")).trim();
        String schoolName = body.get("schoolName") == null ? String.valueOf(school.get("schoolName")) : String.valueOf(body.get("schoolName"));
        validateSchoolUnique(schoolCode, schoolName, id);
        body.forEach((key, value) -> {
            if (!"id".equals(key) && !"createdTime".equals(key)) {
                school.put(key, value);
            }
        });
        school.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord("base_school", id, school);
        mapper.addOperLog(session.adminId(), "基础配置", "UPDATE_SCHOOL", requestUri, body);
    }

    @Override
    public void deleteSchool(AdminSession session, Long id, String requestUri) {
        requireSuperAdmin(session);
        mapper.getById("base_school", id, "学校");
        boolean hasCampus = mapper.listCampuses().stream()
            .anyMatch(item -> Objects.equals(mapper.toLong(item.get("schoolId")), id));
        if (hasCampus) {
            throw new BizException("请先删除该学校下的校区");
        }
        mapper.deleteRecord("base_school", id);
        mapper.addOperLog(session.adminId(), "基础配置", "DELETE_SCHOOL", requestUri, id);
    }

    @Override
    public List<Map<String, Object>> campuses(AdminSession session) {
        return mapper.listCampuses().stream()
            .filter(item -> inCampusScope(session, item.get("id")))
            .map(item -> {
                Map<String, Object> row = mapper.cloneRecord(item);
                Map<String, Object> school = mapper.schoolById(mapper.toLong(item.get("schoolId")));
                row.put("schoolName", school == null ? null : school.get("schoolName"));
                row.put("schoolCode", school == null ? null : school.get("schoolCode"));
                return row;
            })
            .toList();
    }

    @Override
    public void createCampus(AdminSession session, Map<String, Object> body, String requestUri) {
        Long schoolId = resolveAndValidateSchoolId(session, body.get("schoolId"));
        Map<String, Object> school = mapper.schoolById(schoolId);
        if (school == null) {
            throw new BizException("学校不存在");
        }
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("campusCode", textOrDefault(body.get("campusCode"), autoCode("CAM")));
        createCommon(session, "base_campus", payload, requestUri, "基础配置", "CREATE_CAMPUS", List.of("campusName"), map -> {
            map.put("schoolId", schoolId);
            map.put("status", body.getOrDefault("status", 1));
            map.put("cityName", body.get("cityName"));
            map.put("deleted", 0);
        });
    }

    @Override
    public void updateCampus(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        Map<String, Object> campus = mapper.getById("base_campus", id, "校区");
        requireCampusScope(session, campus.get("id"), "无权修改该校区");
        if (body.containsKey("schoolId")) {
            Long schoolId = mapper.toLong(body.get("schoolId"));
            if (schoolId != null) {
                requireSchoolScope(session, schoolId, "无权将校区调整到其他学校");
            }
        }
        updateCommon(session, "base_campus", id, body, requestUri, "基础配置", "UPDATE_CAMPUS");
    }

    @Override
    public void deleteCampus(AdminSession session, Long id, String requestUri) {
        Map<String, Object> campus = mapper.getById("base_campus", id, "校区");
        requireCampusScope(session, campus.get("id"), "无权删除该校区");
        deleteCommon(session, "base_campus", id, requestUri, "基础配置", "DELETE_CAMPUS");
    }

    @Override
    public List<Map<String, Object>> areas(AdminSession session) {
        return mapper.listAreas().stream()
            .filter(item -> inCampusScope(session, item.get("campusId")))
            .map(this::enrichSchoolCampus)
            .toList();
    }

    @Override
    public void createArea(AdminSession session, Map<String, Object> body, String requestUri) {
        Long campusId = mapper.toLong(body.get("campusId"));
        requireCampusScope(session, campusId, "无权在该校区创建区域");
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("areaCode", textOrDefault(body.get("areaCode"), autoCode("ARE")));
        createCommon(session, "base_area", payload, requestUri, "基础配置", "CREATE_AREA", List.of("campusId", "areaName", "areaType"), map -> {
            map.put("sortNo", body.getOrDefault("sortNo", 0));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
    }

    @Override
    public void updateArea(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        Map<String, Object> area = mapper.getById("base_area", id, "区域");
        requireCampusScope(session, area.get("campusId"), "无权修改该区域");
        updateCommon(session, "base_area", id, body, requestUri, "基础配置", "UPDATE_AREA");
    }

    @Override
    public void deleteArea(AdminSession session, Long id, String requestUri) {
        Map<String, Object> area = mapper.getById("base_area", id, "区域");
        requireCampusScope(session, area.get("campusId"), "无权删除该区域");
        deleteCommon(session, "base_area", id, requestUri, "基础配置", "DELETE_AREA");
    }

    @Override
    public List<Map<String, Object>> buildings(AdminSession session) {
        return mapper.listBuildings().stream()
            .filter(item -> inCampusScope(session, item.get("campusId")))
            .map(this::enrichSchoolCampus)
            .toList();
    }

    @Override
    public void createBuilding(AdminSession session, Map<String, Object> body, String requestUri) {
        Long campusId = mapper.toLong(body.get("campusId"));
        requireCampusScope(session, campusId, "无权在该校区创建楼栋");
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("buildingCode", textOrDefault(body.get("buildingCode"), autoCode("BLD")));
        createCommon(session, "base_building", payload, requestUri, "基础配置", "CREATE_BUILDING", List.of("campusId", "areaId", "buildingName", "buildingType"), map -> {
            map.put("floorCount", body.getOrDefault("floorCount", 1));
            map.put("addressDetail", body.get("addressDetail"));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
    }

    @Override
    public void updateBuilding(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        Map<String, Object> building = mapper.getById("base_building", id, "楼栋");
        requireCampusScope(session, building.get("campusId"), "无权修改该楼栋");
        updateCommon(session, "base_building", id, body, requestUri, "基础配置", "UPDATE_BUILDING");
    }

    @Override
    public void deleteBuilding(AdminSession session, Long id, String requestUri) {
        Map<String, Object> building = mapper.getById("base_building", id, "楼栋");
        requireCampusScope(session, building.get("campusId"), "无权删除该楼栋");
        deleteCommon(session, "base_building", id, requestUri, "基础配置", "DELETE_BUILDING");
    }

    @Override
    public List<Map<String, Object>> serviceTypes() {
        return mapper.listServiceTypes();
    }

    @Override
    public void createServiceType(AdminSession session, Map<String, Object> body, String requestUri) {
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("serviceCode", textOrDefault(body.get("serviceCode"), autoCode("SVC")));
        createCommon(session, "base_service_type", payload, requestUri, "基础配置", "CREATE_SERVICE_TYPE", List.of("serviceName"), map -> {
            map.put("sortNo", body.getOrDefault("sortNo", 0));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
    }

    @Override
    public void updateServiceType(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        updateCommon(session, "base_service_type", id, body, requestUri, "基础配置", "UPDATE_SERVICE_TYPE");
    }

    @Override
    public void deleteServiceType(AdminSession session, Long id, String requestUri) {
        deleteCommon(session, "base_service_type", id, requestUri, "基础配置", "DELETE_SERVICE_TYPE");
    }

    @Override
    public List<Map<String, Object>> pricingRules(AdminSession session) {
        return mapper.listPricingRules().stream()
            .filter(item -> inCampusScope(session, item.get("campusId")))
            .map(this::enrichSchoolCampus)
            .toList();
    }

    @Override
    public void createPricingRule(AdminSession session, Map<String, Object> body, String requestUri) {
        Long campusId = mapper.toLong(body.get("campusId"));
        requireCampusScope(session, campusId, "无权在该校区创建计费规则");
        createCommon(session, "base_pricing_rule", body, requestUri, "基础配置", "CREATE_PRICING_RULE", List.of("campusId", "serviceTypeId", "ruleName", "baseFee"), map -> {
            map.put("nightFee", body.getOrDefault("nightFee", 0));
            map.put("peakFee", body.getOrDefault("peakFee", 0));
            map.put("urgentFee", body.getOrDefault("urgentFee", 0));
            map.put("minAmount", body.getOrDefault("minAmount", 0));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
    }

    @Override
    public void updatePricingRule(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        Map<String, Object> rule = mapper.getById("base_pricing_rule", id, "计费规则");
        requireCampusScope(session, rule.get("campusId"), "无权修改该计费规则");
        updateCommon(session, "base_pricing_rule", id, body, requestUri, "基础配置", "UPDATE_PRICING_RULE");
    }

    @Override
    public void deletePricingRule(AdminSession session, Long id, String requestUri) {
        Map<String, Object> rule = mapper.getById("base_pricing_rule", id, "计费规则");
        requireCampusScope(session, rule.get("campusId"), "无权删除该计费规则");
        deleteCommon(session, "base_pricing_rule", id, requestUri, "基础配置", "DELETE_PRICING_RULE");
    }

    @Override
    public List<Map<String, Object>> notices() {
        return mapper.listNotices();
    }

    @Override
    public void createNotice(AdminSession session, Map<String, Object> body, String requestUri) {
        createCommon(session, "mkt_notice", body, requestUri, "基础配置", "CREATE_NOTICE", List.of("title", "content", "noticeType"), map -> {
            map.put("status", body.getOrDefault("status", 1));
            map.put("publishTime", LocalDateTime.now());
            map.put("deleted", 0);
        });
    }

    @Override
    public void updateNotice(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        updateCommon(session, "mkt_notice", id, body, requestUri, "基础配置", "UPDATE_NOTICE");
    }

    @Override
    public void deleteNotice(AdminSession session, Long id, String requestUri) {
        deleteCommon(session, "mkt_notice", id, requestUri, "基础配置", "DELETE_NOTICE");
    }

    @Override
    public List<Map<String, Object>> banners() {
        return mapper.listBanners();
    }

    @Override
    public void createBanner(AdminSession session, Map<String, Object> body, String requestUri) {
        createCommon(session, "mkt_banner", body, requestUri, "基础配置", "CREATE_BANNER", List.of("title", "imageUrl", "linkType"), map -> {
            map.put("linkValue", body.get("linkValue"));
            map.put("sortNo", body.getOrDefault("sortNo", 0));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
    }

    @Override
    public void updateBanner(AdminSession session, Long id, Map<String, Object> body, String requestUri) {
        updateCommon(session, "mkt_banner", id, body, requestUri, "基础配置", "UPDATE_BANNER");
    }

    @Override
    public void deleteBanner(AdminSession session, Long id, String requestUri) {
        deleteCommon(session, "mkt_banner", id, requestUri, "基础配置", "DELETE_BANNER");
    }

    private Long resolveAndValidateSchoolId(AdminSession session, Object schoolIdValue) {
        Long schoolId = mapper.toLong(schoolIdValue);
        if (session.superAdmin()) {
            if (schoolId == null) {
                schoolId = mapper.listSchools().stream().map(item -> mapper.toLong(item.get("id"))).findFirst().orElse(null);
            }
            return schoolId;
        }
        Long scopedSchoolId = session.schoolId();
        if (schoolId != null && !Objects.equals(scopedSchoolId, schoolId)) {
            throw new BizException(403, "无权操作其他学校");
        }
        if (scopedSchoolId == null) {
            throw new BizException(400, "当前管理员未绑定学校");
        }
        return scopedSchoolId;
    }

    private String requiredText(Map<String, Object> body, String field) {
        Object value = body.get(field);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new BizException(field + "不能为空");
        }
        return String.valueOf(value).trim();
    }

    private String textOrDefault(Object value, String defaultValue) {
        if (value == null || String.valueOf(value).isBlank()) {
            return defaultValue;
        }
        return String.valueOf(value).trim();
    }

    private String autoCode(String prefix) {
        String token = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        return prefix + "_" + token;
    }

    private void validateSchoolUnique(String schoolCode, String schoolName, Long ignoreId) {
        String normalizedCode = schoolCode.toUpperCase(Locale.ROOT);
        boolean codeExists = mapper.listSchools().stream()
            .filter(item -> ignoreId == null || !Objects.equals(mapper.toLong(item.get("id")), ignoreId))
            .anyMatch(item -> normalizedCode.equalsIgnoreCase(String.valueOf(item.get("schoolCode"))));
        if (codeExists) {
            throw new BizException("学校编码已存在");
        }
        boolean nameExists = mapper.listSchools().stream()
            .filter(item -> ignoreId == null || !Objects.equals(mapper.toLong(item.get("id")), ignoreId))
            .anyMatch(item -> schoolName.equalsIgnoreCase(String.valueOf(item.get("schoolName"))));
        if (nameExists) {
            throw new BizException("学校名称已存在");
        }
    }

    private void createCommon(AdminSession session,
                              String table,
                              Map<String, Object> body,
                              String requestUri,
                              String module,
                              String bizType,
                              List<String> requiredKeys,
                              Consumer<Map<String, Object>> extraWriter) {
        requiredKeys.forEach(key -> {
            if (body.get(key) == null) {
                throw new BizException(key + "不能为空");
            }
        });
        Map<String, Object> item = mapper.cloneRecord(body);
        item.put("createdTime", LocalDateTime.now());
        item.put("updatedTime", LocalDateTime.now());
        extraWriter.accept(item);
        mapper.insertRecord(table, item);
        mapper.addOperLog(session.adminId(), module, bizType, requestUri, body);
    }

    private void updateCommon(AdminSession session,
                              String table,
                              Long id,
                              Map<String, Object> body,
                              String requestUri,
                              String module,
                              String bizType) {
        Map<String, Object> item = mapper.getById(table, id, "配置项");
        body.forEach((k, v) -> {
            if (!"id".equals(k) && !"createdTime".equals(k)) {
                item.put(k, v);
            }
        });
        item.put("updatedTime", LocalDateTime.now());
        mapper.updateRecord(table, id, item);
        mapper.addOperLog(session.adminId(), module, bizType, requestUri, body);
    }

    private void deleteCommon(AdminSession session, String table, Long id, String requestUri, String module, String bizType) {
        mapper.getById(table, id, "配置项");
        mapper.deleteRecord(table, id);
        mapper.addOperLog(session.adminId(), module, bizType, requestUri, id);
    }

    private boolean inCampusScope(AdminSession session, Object campusIdValue) {
        Long campusId = mapper.toLong(campusIdValue);
        if (campusId == null) {
            return session.superAdmin();
        }
        if (session.superAdmin()) {
            return true;
        }
        Long schoolId = session.schoolId();
        return schoolId != null && mapper.campusBelongsSchool(campusId, schoolId);
    }

    private void requireCampusScope(AdminSession session, Object campusIdValue, String message) {
        if (!inCampusScope(session, campusIdValue)) {
            throw new BizException(403, message);
        }
    }

    private void requireSchoolScope(AdminSession session, Long schoolId, String message) {
        if (session.superAdmin()) {
            return;
        }
        if (!Objects.equals(session.schoolId(), schoolId)) {
            throw new BizException(403, message);
        }
    }

    private void requireSuperAdmin(AdminSession session) {
        if (!session.superAdmin()) {
            throw new BizException(403, "仅超级管理员可执行该操作");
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
