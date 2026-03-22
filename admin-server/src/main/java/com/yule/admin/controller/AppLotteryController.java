package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.dto.lottery.app.AppLotteryDrawRequestDTO;
import com.yule.admin.service.lottery.AppLotteryService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app")
public class AppLotteryController extends BaseAppController {

    private final AppLotteryService appLotteryService;

    public AppLotteryController(AppLotteryService appLotteryService) {
        this.appLotteryService = appLotteryService;
    }

    @GetMapping("/lottery/activities")
    public ApiResponse<List<Map<String, Object>>> activities(HttpServletRequest request) {
        return ApiResponse.success(appLotteryService.activities(currentSession(request)));
    }

    @GetMapping("/lottery/activities/{id}")
    public ApiResponse<Map<String, Object>> activityDetail(HttpServletRequest request, @PathVariable Long id) {
        return ApiResponse.success(appLotteryService.activityDetail(currentSession(request), id));
    }

    @PostMapping("/lottery/draw")
    public ApiResponse<Map<String, Object>> draw(HttpServletRequest request, @RequestBody AppLotteryDrawRequestDTO body) {
        return ApiResponse.success(appLotteryService.draw(currentSession(request), body));
    }

    @GetMapping("/lottery/my-records")
    public ApiResponse<List<Map<String, Object>>> myRecords(HttpServletRequest request) {
        return ApiResponse.success(appLotteryService.myRecords(currentSession(request)));
    }

    @GetMapping("/lottery/my-wins")
    public ApiResponse<List<Map<String, Object>>> myWins(HttpServletRequest request) {
        return ApiResponse.success(appLotteryService.myWins(currentSession(request)));
    }
}

