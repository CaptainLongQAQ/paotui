package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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

    @GetMapping("/api/admin/campuses")
    public ApiResponse<List<Map<String, Object>>> campuses() { return ApiResponse.success(store.listCampuses()); }

    @PostMapping("/api/admin/campuses")
    public ApiResponse<Void> createCampus(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        createCommon("base_campus", body, request, "基础配置", "CREATE_CAMPUS", List.of("campusCode", "campusName"), map -> { map.put("status", body.getOrDefault("status", 1)); map.put("cityName", body.get("cityName")); map.put("deleted", 0); });
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/campuses/{id}")
    public ApiResponse<Void> updateCampus(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) { updateCommon("base_campus", id, body, request, "基础配置", "UPDATE_CAMPUS"); return ApiResponse.success(null); }
    @DeleteMapping("/api/admin/campuses/{id}")
    public ApiResponse<Void> deleteCampus(@PathVariable Long id, HttpServletRequest request) { deleteCommon("base_campus", id, request, "基础配置", "DELETE_CAMPUS"); return ApiResponse.success(null); }

    @GetMapping("/api/admin/areas")
    public ApiResponse<List<Map<String, Object>>> areas() { return ApiResponse.success(store.listAreas()); }
    @PostMapping("/api/admin/areas")
    public ApiResponse<Void> createArea(@RequestBody Map<String, Object> body, HttpServletRequest request) { createCommon("base_area", body, request, "基础配置", "CREATE_AREA", List.of("campusId", "areaCode", "areaName", "areaType"), map -> { map.put("sortNo", body.getOrDefault("sortNo", 0)); map.put("status", body.getOrDefault("status", 1)); map.put("deleted", 0); }); return ApiResponse.success(null); }
    @PutMapping("/api/admin/areas/{id}")
    public ApiResponse<Void> updateArea(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) { updateCommon("base_area", id, body, request, "基础配置", "UPDATE_AREA"); return ApiResponse.success(null); }
    @DeleteMapping("/api/admin/areas/{id}")
    public ApiResponse<Void> deleteArea(@PathVariable Long id, HttpServletRequest request) { deleteCommon("base_area", id, request, "基础配置", "DELETE_AREA"); return ApiResponse.success(null); }

    @GetMapping("/api/admin/buildings")
    public ApiResponse<List<Map<String, Object>>> buildings() { return ApiResponse.success(store.listBuildings()); }
    @PostMapping("/api/admin/buildings")
    public ApiResponse<Void> createBuilding(@RequestBody Map<String, Object> body, HttpServletRequest request) { createCommon("base_building", body, request, "基础配置", "CREATE_BUILDING", List.of("campusId", "areaId", "buildingCode", "buildingName", "buildingType"), map -> { map.put("floorCount", body.getOrDefault("floorCount", 1)); map.put("addressDetail", body.get("addressDetail")); map.put("status", body.getOrDefault("status", 1)); map.put("deleted", 0); }); return ApiResponse.success(null); }
    @PutMapping("/api/admin/buildings/{id}")
    public ApiResponse<Void> updateBuilding(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) { updateCommon("base_building", id, body, request, "基础配置", "UPDATE_BUILDING"); return ApiResponse.success(null); }
    @DeleteMapping("/api/admin/buildings/{id}")
    public ApiResponse<Void> deleteBuilding(@PathVariable Long id, HttpServletRequest request) { deleteCommon("base_building", id, request, "基础配置", "DELETE_BUILDING"); return ApiResponse.success(null); }

    @GetMapping("/api/admin/service-types")
    public ApiResponse<List<Map<String, Object>>> serviceTypes() { return ApiResponse.success(store.listServiceTypes()); }
    @PostMapping("/api/admin/service-types")
    public ApiResponse<Void> createServiceType(@RequestBody Map<String, Object> body, HttpServletRequest request) { createCommon("base_service_type", body, request, "基础配置", "CREATE_SERVICE_TYPE", List.of("serviceCode", "serviceName"), map -> { map.put("sortNo", body.getOrDefault("sortNo", 0)); map.put("status", body.getOrDefault("status", 1)); map.put("deleted", 0); }); return ApiResponse.success(null); }
    @PutMapping("/api/admin/service-types/{id}")
    public ApiResponse<Void> updateServiceType(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) { updateCommon("base_service_type", id, body, request, "基础配置", "UPDATE_SERVICE_TYPE"); return ApiResponse.success(null); }
    @DeleteMapping("/api/admin/service-types/{id}")
    public ApiResponse<Void> deleteServiceType(@PathVariable Long id, HttpServletRequest request) { deleteCommon("base_service_type", id, request, "基础配置", "DELETE_SERVICE_TYPE"); return ApiResponse.success(null); }

    @GetMapping("/api/admin/pricing-rules")
    public ApiResponse<List<Map<String, Object>>> pricingRules() { return ApiResponse.success(store.listPricingRules()); }
    @PostMapping("/api/admin/pricing-rules")
    public ApiResponse<Void> createPricingRule(@RequestBody Map<String, Object> body, HttpServletRequest request) { createCommon("base_pricing_rule", body, request, "基础配置", "CREATE_PRICING_RULE", List.of("campusId", "serviceTypeId", "ruleName", "baseFee"), map -> { map.put("nightFee", body.getOrDefault("nightFee", 0)); map.put("peakFee", body.getOrDefault("peakFee", 0)); map.put("urgentFee", body.getOrDefault("urgentFee", 0)); map.put("minAmount", body.getOrDefault("minAmount", 0)); map.put("status", body.getOrDefault("status", 1)); map.put("deleted", 0); }); return ApiResponse.success(null); }
    @PutMapping("/api/admin/pricing-rules/{id}")
    public ApiResponse<Void> updatePricingRule(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) { updateCommon("base_pricing_rule", id, body, request, "基础配置", "UPDATE_PRICING_RULE"); return ApiResponse.success(null); }
    @DeleteMapping("/api/admin/pricing-rules/{id}")
    public ApiResponse<Void> deletePricingRule(@PathVariable Long id, HttpServletRequest request) { deleteCommon("base_pricing_rule", id, request, "基础配置", "DELETE_PRICING_RULE"); return ApiResponse.success(null); }

    @GetMapping("/api/admin/notices")
    public ApiResponse<List<Map<String, Object>>> notices() { return ApiResponse.success(store.listNotices()); }
    @PostMapping("/api/admin/notices")
    public ApiResponse<Void> createNotice(@RequestBody Map<String, Object> body, HttpServletRequest request) { createCommon("mkt_notice", body, request, "基础配置", "CREATE_NOTICE", List.of("title", "content", "noticeType"), map -> { map.put("status", body.getOrDefault("status", 1)); map.put("publishTime", LocalDateTime.now()); map.put("deleted", 0); }); return ApiResponse.success(null); }
    @PutMapping("/api/admin/notices/{id}")
    public ApiResponse<Void> updateNotice(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) { updateCommon("mkt_notice", id, body, request, "基础配置", "UPDATE_NOTICE"); return ApiResponse.success(null); }
    @DeleteMapping("/api/admin/notices/{id}")
    public ApiResponse<Void> deleteNotice(@PathVariable Long id, HttpServletRequest request) { deleteCommon("mkt_notice", id, request, "基础配置", "DELETE_NOTICE"); return ApiResponse.success(null); }

    @GetMapping("/api/admin/banners")
    public ApiResponse<List<Map<String, Object>>> banners() { return ApiResponse.success(store.listBanners()); }
    @PostMapping("/api/admin/banners")
    public ApiResponse<Void> createBanner(@RequestBody Map<String, Object> body, HttpServletRequest request) { createCommon("mkt_banner", body, request, "基础配置", "CREATE_BANNER", List.of("title", "imageUrl", "linkType"), map -> { map.put("linkValue", body.get("linkValue")); map.put("sortNo", body.getOrDefault("sortNo", 0)); map.put("status", body.getOrDefault("status", 1)); map.put("deleted", 0); }); return ApiResponse.success(null); }
    @PutMapping("/api/admin/banners/{id}")
    public ApiResponse<Void> updateBanner(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) { updateCommon("mkt_banner", id, body, request, "基础配置", "UPDATE_BANNER"); return ApiResponse.success(null); }
    @DeleteMapping("/api/admin/banners/{id}")
    public ApiResponse<Void> deleteBanner(@PathVariable Long id, HttpServletRequest request) { deleteCommon("mkt_banner", id, request, "基础配置", "DELETE_BANNER"); return ApiResponse.success(null); }

    private void createCommon(String table, Map<String, Object> body, HttpServletRequest request, String module, String bizType, List<String> requiredKeys, Consumer<Map<String, Object>> extraWriter) {
        requiredKeys.forEach(key -> { if (body.get(key) == null) throw new BizException(key + "不能为空"); });
        Map<String, Object> item = store.cloneRecord(body);
        item.put("createdTime", LocalDateTime.now());
        item.put("updatedTime", LocalDateTime.now());
        extraWriter.accept(item);
        store.insertRecord(table, item);
        store.addOperLog(currentAdminId(request), module, bizType, request.getRequestURI(), body, true, null);
    }

    private void updateCommon(String table, Long id, Map<String, Object> body, HttpServletRequest request, String module, String bizType) {
        Map<String, Object> item = store.getById(table, id, "配置项");
        body.forEach((k, v) -> { if (!"id".equals(k) && !"createdTime".equals(k)) item.put(k, v); });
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
