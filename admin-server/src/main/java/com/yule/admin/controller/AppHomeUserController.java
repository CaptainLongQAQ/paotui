package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.home.app.AppHomeAddressRequestDTO;
import com.yule.admin.dto.home.app.AppHomeSelectCampusRequestDTO;
import com.yule.admin.dto.home.app.AppHomeUpdateProfileRequestDTO;
import com.yule.admin.service.home.AppHomeUserService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app")
@Validated
public class AppHomeUserController {

    private final AppHomeUserService appHomeUserService;

    public AppHomeUserController(AppHomeUserService appHomeUserService) {
        this.appHomeUserService = appHomeUserService;
    }

    @GetMapping("/home/index")
    public ApiResponse<Map<String, Object>> home(HttpServletRequest request) {
        return appHomeUserService.home(request);
    }

    @GetMapping("/base/schools")
    public ApiResponse<List<Map<String, Object>>> schools() {
        return appHomeUserService.schools();
    }

    @GetMapping("/base/campuses")
    public ApiResponse<List<Map<String, Object>>> campuses(@RequestParam(required = false) Long schoolId) {
        return appHomeUserService.campuses(schoolId);
    }

    @GetMapping("/base/areas")
    public ApiResponse<List<Map<String, Object>>> areas(@RequestParam(required = false) Long campusId) {
        return appHomeUserService.areas(campusId);
    }

    @GetMapping("/base/buildings")
    public ApiResponse<List<Map<String, Object>>> buildings(@RequestParam(required = false) Long campusId,
                                                            @RequestParam(required = false) Long areaId) {
        return appHomeUserService.buildings(campusId, areaId);
    }

    @GetMapping("/base/service-types")
    public ApiResponse<List<Map<String, Object>>> serviceTypes() {
        return appHomeUserService.serviceTypes();
    }

    @GetMapping("/base/notices")
    public ApiResponse<List<Map<String, Object>>> notices() {
        return appHomeUserService.notices();
    }

    @GetMapping("/base/notices/{id}")
    public ApiResponse<Map<String, Object>> noticeDetail(@PathVariable Long id) {
        return appHomeUserService.noticeDetail(id);
    }

    @GetMapping("/user/profile")
    public ApiResponse<Map<String, Object>> profile(HttpServletRequest request) {
        return appHomeUserService.profile(request);
    }

    @PutMapping("/user/profile")
    public ApiResponse<Map<String, Object>> updateProfile(HttpServletRequest request, @RequestBody AppHomeUpdateProfileRequestDTO body) {
        return appHomeUserService.updateProfile(request, body);
    }

    @PutMapping("/user/select-campus")
    public ApiResponse<Map<String, Object>> selectCampus(HttpServletRequest request, @RequestBody AppHomeSelectCampusRequestDTO body) {
        return appHomeUserService.selectCampus(request, body);
    }

    @GetMapping("/user/addresses")
    public ApiResponse<List<Map<String, Object>>> addresses(HttpServletRequest request) {
        return appHomeUserService.addresses(request);
    }

    @PostMapping("/user/addresses")
    public ApiResponse<Map<String, Object>> createAddress(HttpServletRequest request, @RequestBody AppHomeAddressRequestDTO body) {
        return appHomeUserService.createAddress(request, body);
    }

    @PutMapping("/user/addresses/{id}")
    public ApiResponse<Map<String, Object>> updateAddress(HttpServletRequest request, @PathVariable Long id, @RequestBody AppHomeAddressRequestDTO body) {
        return appHomeUserService.updateAddress(request, id, body);
    }

    @DeleteMapping("/user/addresses/{id}")
    public ApiResponse<Void> deleteAddress(HttpServletRequest request, @PathVariable Long id) {
        return appHomeUserService.deleteAddress(request, id);
    }

    @PutMapping("/user/addresses/{id}/default")
    public ApiResponse<Void> setDefaultAddress(HttpServletRequest request, @PathVariable Long id) {
        return appHomeUserService.setDefaultAddress(request, id);
    }

    @GetMapping("/coupon/my")
    public ApiResponse<List<Map<String, Object>>> myCoupons(HttpServletRequest request) {
        return appHomeUserService.myCoupons(request);
    }

    @PostMapping("/coupon/receive/{templateId}")
    public ApiResponse<Map<String, Object>> receiveCoupon(HttpServletRequest request, @PathVariable Long templateId) {
        return appHomeUserService.receiveCoupon(request, templateId);
    }

    @GetMapping("/coupon/available")
    public ApiResponse<List<Map<String, Object>>> availableCoupons(HttpServletRequest request,
                                                                   @RequestParam(required = false) Double amount) {
        return appHomeUserService.availableCoupons(request, amount);
    }

    @GetMapping("/message/list")
    public ApiResponse<List<Map<String, Object>>> messages(HttpServletRequest request) {
        return appHomeUserService.messages(request);
    }

    @PutMapping("/message/{id}/read")
    public ApiResponse<Void> readMessage(HttpServletRequest request, @PathVariable Long id) {
        return appHomeUserService.readMessage(request, id);
    }
}
