package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ConfigAdminController extends BaseAdminController {

    private final InMemoryDataStore store;

    public ConfigAdminController(InMemoryDataStore store) {
        this.store = store;
    }

    @GetMapping("/api/admin/schools")
    public ApiResponse<List<Map<String, Object>>> schools(HttpServletRequest request) {
        List<Map<String, Object>> records = store.listSchools().stream()
            .filter(item -> isSuperAdmin(request) || Objects.equals(store.toLong(item.get("id")), currentSchoolId(request)))
            .map(store::cloneRecord)
            .toList();
        return ApiResponse.success(records);
    }

    @PostMapping("/api/admin/schools")
    public ApiResponse<Void> createSchool(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireSuperAdmin(request);
        String schoolCode = textOrDefault(body.get("schoolCode"), autoCode("SCH"));
        String schoolName = requiredText(body, "schoolName");
        validateSchoolUnique(schoolCode, schoolName, null);

        Map<String, Object> school = store.insertRecord("base_school", store.record(
            "schoolCode", schoolCode.toUpperCase(Locale.ROOT),
            "schoolName", schoolName,
            "status", body.getOrDefault("status", 1),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));

        String mainCampusName = textOrDefault(body.get("mainCampusName"), schoolName + "主校区");
        String mainCampusCode = textOrDefault(body.get("mainCampusCode"), schoolCode.toUpperCase(Locale.ROOT) + "_MAIN");
        store.insertRecord("base_campus", store.record(
            "schoolId", school.get("id"),
            "campusCode", mainCampusCode,
            "campusName", mainCampusName,
            "cityName", body.get("cityName"),
            "status", 1,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));

        store.addOperLog(currentAdminId(request), "基础配置", "CREATE_SCHOOL", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/schools/{id}")
    public ApiResponse<Void> updateSchool(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireSuperAdmin(request);
        Map<String, Object> school = store.getById("base_school", id, "学校");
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
        store.updateRecord("base_school", id, school);
        store.addOperLog(currentAdminId(request), "基础配置", "UPDATE_SCHOOL", request.getRequestURI(), body, true, null);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/schools/{id}")
    public ApiResponse<Void> deleteSchool(@PathVariable Long id, HttpServletRequest request) {
        requireSuperAdmin(request);
        store.getById("base_school", id, "学校");
        boolean hasCampus = store.listCampuses().stream()
            .anyMatch(item -> Objects.equals(store.toLong(item.get("schoolId")), id));
        if (hasCampus) {
            throw new BizException("请先删除该学校下的校区");
        }
        store.deleteRecord("base_school", id);
        store.addOperLog(currentAdminId(request), "基础配置", "DELETE_SCHOOL", request.getRequestURI(), id, true, null);
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/campuses")
    public ApiResponse<List<Map<String, Object>>> campuses(HttpServletRequest request) {
        List<Map<String, Object>> records = store.listCampuses().stream()
            .filter(item -> inCampusScope(request, store, item.get("id")))
            .map(item -> {
                Map<String, Object> row = store.cloneRecord(item);
                Map<String, Object> school = store.schoolById(store.toLong(item.get("schoolId")));
                row.put("schoolName", school == null ? null : school.get("schoolName"));
                row.put("schoolCode", school == null ? null : school.get("schoolCode"));
                return row;
            })
            .toList();
        return ApiResponse.success(records);
    }

    @PostMapping("/api/admin/campuses")
    public ApiResponse<Void> createCampus(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long schoolId = resolveAndValidateSchoolId(request, body.get("schoolId"));
        Map<String, Object> school = store.schoolById(schoolId);
        if (school == null) {
            throw new BizException("学校不存在");
        }
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("campusCode", textOrDefault(body.get("campusCode"), autoCode("CAM")));
        createCommon("base_campus", payload, request, "基础配置", "CREATE_CAMPUS", List.of("campusName"), map -> {
            map.put("schoolId", schoolId);
            map.put("status", body.getOrDefault("status", 1));
            map.put("cityName", body.get("cityName"));
            map.put("deleted", 0);
        });
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/campuses/{id}")
    public ApiResponse<Void> updateCampus(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> campus = store.getById("base_campus", id, "校区");
        requireCampusScope(request, store, campus.get("id"), "无权修改该校区");
        if (body.containsKey("schoolId")) {
            Long schoolId = store.toLong(body.get("schoolId"));
            if (schoolId != null) {
                requireSchoolScope(request, schoolId, "无权将校区调整到其他学校");
            }
        }
        updateCommon("base_campus", id, body, request, "基础配置", "UPDATE_CAMPUS");
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/campuses/{id}")
    public ApiResponse<Void> deleteCampus(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> campus = store.getById("base_campus", id, "校区");
        requireCampusScope(request, store, campus.get("id"), "无权删除该校区");
        deleteCommon("base_campus", id, request, "基础配置", "DELETE_CAMPUS");
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/areas")
    public ApiResponse<List<Map<String, Object>>> areas(HttpServletRequest request) {
        return ApiResponse.success(store.listAreas().stream()
            .filter(item -> inCampusScope(request, store, item.get("campusId")))
            .map(item -> enrichSchoolCampus(store, item))
            .toList());
    }

    @PostMapping("/api/admin/areas")
    public ApiResponse<Void> createArea(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long campusId = store.toLong(body.get("campusId"));
        requireCampusScope(request, store, campusId, "无权在该校区创建区域");
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("areaCode", textOrDefault(body.get("areaCode"), autoCode("ARE")));
        createCommon("base_area", payload, request, "基础配置", "CREATE_AREA", List.of("campusId", "areaName", "areaType"), map -> {
            map.put("sortNo", body.getOrDefault("sortNo", 0));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/areas/{id}")
    public ApiResponse<Void> updateArea(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> area = store.getById("base_area", id, "区域");
        requireCampusScope(request, store, area.get("campusId"), "无权修改该区域");
        updateCommon("base_area", id, body, request, "基础配置", "UPDATE_AREA");
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/areas/{id}")
    public ApiResponse<Void> deleteArea(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> area = store.getById("base_area", id, "区域");
        requireCampusScope(request, store, area.get("campusId"), "无权删除该区域");
        deleteCommon("base_area", id, request, "基础配置", "DELETE_AREA");
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/buildings")
    public ApiResponse<List<Map<String, Object>>> buildings(HttpServletRequest request) {
        return ApiResponse.success(store.listBuildings().stream()
            .filter(item -> inCampusScope(request, store, item.get("campusId")))
            .map(item -> enrichSchoolCampus(store, item))
            .toList());
    }

    @PostMapping("/api/admin/buildings")
    public ApiResponse<Void> createBuilding(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long campusId = store.toLong(body.get("campusId"));
        requireCampusScope(request, store, campusId, "无权在该校区创建楼栋");
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("buildingCode", textOrDefault(body.get("buildingCode"), autoCode("BLD")));
        createCommon("base_building", payload, request, "基础配置", "CREATE_BUILDING", List.of("campusId", "areaId", "buildingName", "buildingType"), map -> {
            map.put("floorCount", body.getOrDefault("floorCount", 1));
            map.put("addressDetail", body.get("addressDetail"));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/buildings/{id}")
    public ApiResponse<Void> updateBuilding(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> building = store.getById("base_building", id, "楼栋");
        requireCampusScope(request, store, building.get("campusId"), "无权修改该楼栋");
        updateCommon("base_building", id, body, request, "基础配置", "UPDATE_BUILDING");
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/buildings/{id}")
    public ApiResponse<Void> deleteBuilding(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> building = store.getById("base_building", id, "楼栋");
        requireCampusScope(request, store, building.get("campusId"), "无权删除该楼栋");
        deleteCommon("base_building", id, request, "基础配置", "DELETE_BUILDING");
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/service-types")
    public ApiResponse<List<Map<String, Object>>> serviceTypes() {
        return ApiResponse.success(store.listServiceTypes());
    }

    @PostMapping("/api/admin/service-types")
    public ApiResponse<Void> createServiceType(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>(body);
        payload.put("serviceCode", textOrDefault(body.get("serviceCode"), autoCode("SVC")));
        createCommon("base_service_type", payload, request, "基础配置", "CREATE_SERVICE_TYPE", List.of("serviceName"), map -> {
            map.put("sortNo", body.getOrDefault("sortNo", 0));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/service-types/{id}")
    public ApiResponse<Void> updateServiceType(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        updateCommon("base_service_type", id, body, request, "基础配置", "UPDATE_SERVICE_TYPE");
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/service-types/{id}")
    public ApiResponse<Void> deleteServiceType(@PathVariable Long id, HttpServletRequest request) {
        deleteCommon("base_service_type", id, request, "基础配置", "DELETE_SERVICE_TYPE");
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/pricing-rules")
    public ApiResponse<List<Map<String, Object>>> pricingRules(HttpServletRequest request) {
        return ApiResponse.success(store.listPricingRules().stream()
            .filter(item -> inCampusScope(request, store, item.get("campusId")))
            .map(item -> enrichSchoolCampus(store, item))
            .toList());
    }

    @PostMapping("/api/admin/pricing-rules")
    public ApiResponse<Void> createPricingRule(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Long campusId = store.toLong(body.get("campusId"));
        requireCampusScope(request, store, campusId, "无权在该校区创建计费规则");
        createCommon("base_pricing_rule", body, request, "基础配置", "CREATE_PRICING_RULE", List.of("campusId", "serviceTypeId", "ruleName", "baseFee"), map -> {
            map.put("nightFee", body.getOrDefault("nightFee", 0));
            map.put("peakFee", body.getOrDefault("peakFee", 0));
            map.put("urgentFee", body.getOrDefault("urgentFee", 0));
            map.put("minAmount", body.getOrDefault("minAmount", 0));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/pricing-rules/{id}")
    public ApiResponse<Void> updatePricingRule(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        Map<String, Object> rule = store.getById("base_pricing_rule", id, "计费规则");
        requireCampusScope(request, store, rule.get("campusId"), "无权修改该计费规则");
        updateCommon("base_pricing_rule", id, body, request, "基础配置", "UPDATE_PRICING_RULE");
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/pricing-rules/{id}")
    public ApiResponse<Void> deletePricingRule(@PathVariable Long id, HttpServletRequest request) {
        Map<String, Object> rule = store.getById("base_pricing_rule", id, "计费规则");
        requireCampusScope(request, store, rule.get("campusId"), "无权删除该计费规则");
        deleteCommon("base_pricing_rule", id, request, "基础配置", "DELETE_PRICING_RULE");
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/notices")
    public ApiResponse<List<Map<String, Object>>> notices() {
        return ApiResponse.success(store.listNotices());
    }

    @PostMapping("/api/admin/notices")
    public ApiResponse<Void> createNotice(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        createCommon("mkt_notice", body, request, "基础配置", "CREATE_NOTICE", List.of("title", "content", "noticeType"), map -> {
            map.put("status", body.getOrDefault("status", 1));
            map.put("publishTime", LocalDateTime.now());
            map.put("deleted", 0);
        });
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/notices/{id}")
    public ApiResponse<Void> updateNotice(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        updateCommon("mkt_notice", id, body, request, "基础配置", "UPDATE_NOTICE");
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/notices/{id}")
    public ApiResponse<Void> deleteNotice(@PathVariable Long id, HttpServletRequest request) {
        deleteCommon("mkt_notice", id, request, "基础配置", "DELETE_NOTICE");
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/banners")
    public ApiResponse<List<Map<String, Object>>> banners() {
        return ApiResponse.success(store.listBanners());
    }

    @PostMapping("/api/admin/banners")
    public ApiResponse<Void> createBanner(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        createCommon("mkt_banner", body, request, "基础配置", "CREATE_BANNER", List.of("title", "imageUrl", "linkType"), map -> {
            map.put("linkValue", body.get("linkValue"));
            map.put("sortNo", body.getOrDefault("sortNo", 0));
            map.put("status", body.getOrDefault("status", 1));
            map.put("deleted", 0);
        });
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/banners/{id}")
    public ApiResponse<Void> updateBanner(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        updateCommon("mkt_banner", id, body, request, "基础配置", "UPDATE_BANNER");
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/banners/{id}")
    public ApiResponse<Void> deleteBanner(@PathVariable Long id, HttpServletRequest request) {
        deleteCommon("mkt_banner", id, request, "基础配置", "DELETE_BANNER");
        return ApiResponse.success(null);
    }

    private Long resolveAndValidateSchoolId(HttpServletRequest request, Object schoolIdValue) {
        Long schoolId = store.toLong(schoolIdValue);
        if (isSuperAdmin(request)) {
            if (schoolId == null) {
                schoolId = store.listSchools().stream().map(item -> store.toLong(item.get("id"))).findFirst().orElse(null);
            }
            return schoolId;
        }
        Long scopedSchoolId = currentSchoolId(request);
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
        boolean codeExists = store.listSchools().stream()
            .filter(item -> ignoreId == null || !Objects.equals(store.toLong(item.get("id")), ignoreId))
            .anyMatch(item -> normalizedCode.equalsIgnoreCase(String.valueOf(item.get("schoolCode"))));
        if (codeExists) {
            throw new BizException("学校编码已存在");
        }
        boolean nameExists = store.listSchools().stream()
            .filter(item -> ignoreId == null || !Objects.equals(store.toLong(item.get("id")), ignoreId))
            .anyMatch(item -> schoolName.equalsIgnoreCase(String.valueOf(item.get("schoolName"))));
        if (nameExists) {
            throw new BizException("学校名称已存在");
        }
    }

    private void createCommon(String table, Map<String, Object> body, HttpServletRequest request, String module, String bizType, List<String> requiredKeys, Consumer<Map<String, Object>> extraWriter) {
        requiredKeys.forEach(key -> {
            if (body.get(key) == null) {
                throw new BizException(key + "不能为空");
            }
        });
        Map<String, Object> item = store.cloneRecord(body);
        item.put("createdTime", LocalDateTime.now());
        item.put("updatedTime", LocalDateTime.now());
        extraWriter.accept(item);
        store.insertRecord(table, item);
        store.addOperLog(currentAdminId(request), module, bizType, request.getRequestURI(), body, true, null);
    }

    private void updateCommon(String table, Long id, Map<String, Object> body, HttpServletRequest request, String module, String bizType) {
        Map<String, Object> item = store.getById(table, id, "配置项");
        body.forEach((k, v) -> {
            if (!"id".equals(k) && !"createdTime".equals(k)) {
                item.put(k, v);
            }
        });
        item.put("updatedTime", LocalDateTime.now());
        store.updateRecord(table, id, item);
        store.addOperLog(currentAdminId(request), module, bizType, request.getRequestURI(), body, true, null);
    }

    private void deleteCommon(String table, Long id, HttpServletRequest request, String module, String bizType) {
        store.getById(table, id, "配置项");
        store.deleteRecord(table, id);
        store.addOperLog(currentAdminId(request), module, bizType, request.getRequestURI(), id, true, null);
    }
}
