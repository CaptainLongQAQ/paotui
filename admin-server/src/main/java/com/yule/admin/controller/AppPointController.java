package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.service.point.AppPointService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app")
public class AppPointController extends BaseAppController {

    private final AppPointService appPointService;

    public AppPointController(AppPointService appPointService) {
        this.appPointService = appPointService;
    }

    @GetMapping("/points/overview")
    public ApiResponse<Map<String, Object>> overview(HttpServletRequest request) {
        return ApiResponse.success(appPointService.overview(currentSession(request)));
    }

    @GetMapping("/points/records")
    public ApiResponse<List<Map<String, Object>>> records(HttpServletRequest request,
                                                          @RequestParam(defaultValue = "1") int pageNum,
                                                          @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(appPointService.records(currentSession(request), pageNum, pageSize));
    }

    @GetMapping("/signin/status")
    public ApiResponse<Map<String, Object>> signInStatus(HttpServletRequest request) {
        return ApiResponse.success(appPointService.signInStatus(currentSession(request)));
    }

    @PostMapping("/signin")
    public ApiResponse<Map<String, Object>> signIn(HttpServletRequest request) {
        return ApiResponse.success(appPointService.signIn(currentSession(request)));
    }

    @GetMapping("/signin/records")
    public ApiResponse<List<Map<String, Object>>> signInRecords(HttpServletRequest request,
                                                                @RequestParam(defaultValue = "7") int limit) {
        return ApiResponse.success(appPointService.signInRecords(currentSession(request), limit));
    }
}

