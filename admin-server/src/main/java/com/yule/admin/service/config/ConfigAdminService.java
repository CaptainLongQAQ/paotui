package com.yule.admin.service.config;

import com.yule.admin.security.AdminSession;
import java.util.List;
import java.util.Map;

public interface ConfigAdminService {

    List<Map<String, Object>> schools(AdminSession session);

    void createSchool(AdminSession session, Map<String, Object> body, String requestUri);

    void updateSchool(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deleteSchool(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> campuses(AdminSession session);

    void createCampus(AdminSession session, Map<String, Object> body, String requestUri);

    void updateCampus(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deleteCampus(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> areas(AdminSession session);

    void createArea(AdminSession session, Map<String, Object> body, String requestUri);

    void updateArea(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deleteArea(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> buildings(AdminSession session);

    void createBuilding(AdminSession session, Map<String, Object> body, String requestUri);

    void updateBuilding(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deleteBuilding(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> serviceTypes();

    void createServiceType(AdminSession session, Map<String, Object> body, String requestUri);

    void updateServiceType(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deleteServiceType(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> pricingRules(AdminSession session);

    void createPricingRule(AdminSession session, Map<String, Object> body, String requestUri);

    void updatePricingRule(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deletePricingRule(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> notices();

    void createNotice(AdminSession session, Map<String, Object> body, String requestUri);

    void updateNotice(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deleteNotice(AdminSession session, Long id, String requestUri);

    List<Map<String, Object>> banners();

    void createBanner(AdminSession session, Map<String, Object> body, String requestUri);

    void updateBanner(AdminSession session, Long id, Map<String, Object> body, String requestUri);

    void deleteBanner(AdminSession session, Long id, String requestUri);
}
