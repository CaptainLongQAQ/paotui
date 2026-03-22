package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.service.config.ConfigAdminService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ConfigAdminController extends BaseAdminController {

    private final ConfigAdminService configAdminService;

    public ConfigAdminController(ConfigAdminService configAdminService) {
        this.configAdminService = configAdminService;
    }

    @GetMapping("/api/admin/schools")
    public ApiResponse<List<Map<String, Object>>> schools(HttpServletRequest request) {
        return ApiResponse.success(configAdminService.schools(currentSession(request)));
    }

    @PostMapping("/api/admin/schools")
    public ApiResponse<Void> createSchool(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.createSchool(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/schools/{id}")
    public ApiResponse<Void> updateSchool(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.updateSchool(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/schools/{id}")
    public ApiResponse<Void> deleteSchool(@PathVariable Long id, HttpServletRequest request) {
        configAdminService.deleteSchool(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/campuses")
    public ApiResponse<List<Map<String, Object>>> campuses(HttpServletRequest request) {
        return ApiResponse.success(configAdminService.campuses(currentSession(request)));
    }

    @PostMapping("/api/admin/campuses")
    public ApiResponse<Void> createCampus(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.createCampus(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/campuses/{id}")
    public ApiResponse<Void> updateCampus(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.updateCampus(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/campuses/{id}")
    public ApiResponse<Void> deleteCampus(@PathVariable Long id, HttpServletRequest request) {
        configAdminService.deleteCampus(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/areas")
    public ApiResponse<List<Map<String, Object>>> areas(HttpServletRequest request) {
        return ApiResponse.success(configAdminService.areas(currentSession(request)));
    }

    @PostMapping("/api/admin/areas")
    public ApiResponse<Void> createArea(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.createArea(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/areas/{id}")
    public ApiResponse<Void> updateArea(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.updateArea(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/areas/{id}")
    public ApiResponse<Void> deleteArea(@PathVariable Long id, HttpServletRequest request) {
        configAdminService.deleteArea(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/buildings")
    public ApiResponse<List<Map<String, Object>>> buildings(HttpServletRequest request) {
        return ApiResponse.success(configAdminService.buildings(currentSession(request)));
    }

    @PostMapping("/api/admin/buildings")
    public ApiResponse<Void> createBuilding(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.createBuilding(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/buildings/{id}")
    public ApiResponse<Void> updateBuilding(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.updateBuilding(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/buildings/{id}")
    public ApiResponse<Void> deleteBuilding(@PathVariable Long id, HttpServletRequest request) {
        configAdminService.deleteBuilding(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/service-types")
    public ApiResponse<List<Map<String, Object>>> serviceTypes() {
        return ApiResponse.success(configAdminService.serviceTypes());
    }

    @PostMapping("/api/admin/service-types")
    public ApiResponse<Void> createServiceType(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.createServiceType(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/service-types/{id}")
    public ApiResponse<Void> updateServiceType(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.updateServiceType(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/service-types/{id}")
    public ApiResponse<Void> deleteServiceType(@PathVariable Long id, HttpServletRequest request) {
        configAdminService.deleteServiceType(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/pricing-rules")
    public ApiResponse<List<Map<String, Object>>> pricingRules(HttpServletRequest request) {
        return ApiResponse.success(configAdminService.pricingRules(currentSession(request)));
    }

    @PostMapping("/api/admin/pricing-rules")
    public ApiResponse<Void> createPricingRule(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.createPricingRule(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/pricing-rules/{id}")
    public ApiResponse<Void> updatePricingRule(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.updatePricingRule(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/pricing-rules/{id}")
    public ApiResponse<Void> deletePricingRule(@PathVariable Long id, HttpServletRequest request) {
        configAdminService.deletePricingRule(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/notices")
    public ApiResponse<List<Map<String, Object>>> notices() {
        return ApiResponse.success(configAdminService.notices());
    }

    @PostMapping("/api/admin/notices")
    public ApiResponse<Void> createNotice(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.createNotice(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/notices/{id}")
    public ApiResponse<Void> updateNotice(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.updateNotice(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/notices/{id}")
    public ApiResponse<Void> deleteNotice(@PathVariable Long id, HttpServletRequest request) {
        configAdminService.deleteNotice(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @GetMapping("/api/admin/banners")
    public ApiResponse<List<Map<String, Object>>> banners() {
        return ApiResponse.success(configAdminService.banners());
    }

    @PostMapping("/api/admin/banners")
    public ApiResponse<Void> createBanner(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.createBanner(currentSession(request), body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @PutMapping("/api/admin/banners/{id}")
    public ApiResponse<Void> updateBanner(@PathVariable Long id, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        configAdminService.updateBanner(currentSession(request), id, body, request.getRequestURI());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/api/admin/banners/{id}")
    public ApiResponse<Void> deleteBanner(@PathVariable Long id, HttpServletRequest request) {
        configAdminService.deleteBanner(currentSession(request), id, request.getRequestURI());
        return ApiResponse.success(null);
    }
}
