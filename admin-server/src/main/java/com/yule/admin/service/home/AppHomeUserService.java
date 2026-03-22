package com.yule.admin.service.home;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.home.app.AppHomeAddressRequestDTO;
import com.yule.admin.dto.home.app.AppHomeSelectCampusRequestDTO;
import com.yule.admin.dto.home.app.AppHomeUpdateProfileRequestDTO;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

public interface AppHomeUserService {

    ApiResponse<Map<String, Object>> home(HttpServletRequest request);

    ApiResponse<List<Map<String, Object>>> schools();

    ApiResponse<List<Map<String, Object>>> campuses(Long schoolId);

    ApiResponse<List<Map<String, Object>>> areas(Long campusId);

    ApiResponse<List<Map<String, Object>>> buildings(Long campusId, Long areaId);

    ApiResponse<List<Map<String, Object>>> serviceTypes();

    ApiResponse<List<Map<String, Object>>> notices();

    ApiResponse<Map<String, Object>> noticeDetail(Long id);

    ApiResponse<Map<String, Object>> profile(HttpServletRequest request);

    ApiResponse<Map<String, Object>> updateProfile(HttpServletRequest request, AppHomeUpdateProfileRequestDTO body);

    ApiResponse<Map<String, Object>> selectCampus(HttpServletRequest request, AppHomeSelectCampusRequestDTO body);

    ApiResponse<List<Map<String, Object>>> addresses(HttpServletRequest request);

    ApiResponse<Map<String, Object>> createAddress(HttpServletRequest request, AppHomeAddressRequestDTO body);

    ApiResponse<Map<String, Object>> updateAddress(HttpServletRequest request, Long id, AppHomeAddressRequestDTO body);

    ApiResponse<Void> deleteAddress(HttpServletRequest request, Long id);

    ApiResponse<Void> setDefaultAddress(HttpServletRequest request, Long id);

    ApiResponse<List<Map<String, Object>>> myCoupons(HttpServletRequest request);

    ApiResponse<Map<String, Object>> receiveCoupon(HttpServletRequest request, Long templateId);

    ApiResponse<List<Map<String, Object>>> availableCoupons(HttpServletRequest request, Double amount);

    ApiResponse<List<Map<String, Object>>> messages(HttpServletRequest request);

    ApiResponse<Void> readMessage(HttpServletRequest request, Long id);
}
