package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.store.InMemoryDataStore;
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

    private final InMemoryDataStore store;
    private final PointLotteryService pointLotteryService;

    public AppLotteryController(InMemoryDataStore store, PointLotteryService pointLotteryService) {
        this.store = store;
        this.pointLotteryService = pointLotteryService;
    }

    @GetMapping("/lottery/activities")
    public ApiResponse<List<Map<String, Object>>> activities(HttpServletRequest request) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(pointLotteryService.listAvailableActivities(
            currentSchoolId(request, store),
            currentCampusId(request, store)
        ));
    }

    @GetMapping("/lottery/activities/{id}")
    public ApiResponse<Map<String, Object>> activityDetail(HttpServletRequest request, @PathVariable Long id) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(pointLotteryService.activityDetail(
            id,
            currentSchoolId(request, store),
            currentCampusId(request, store)
        ));
    }

    @PostMapping("/lottery/draw")
    public ApiResponse<Map<String, Object>> draw(HttpServletRequest request, @RequestBody DrawRequest body) {
        requireSchoolCampusSelected(request, store);
        if (body == null || body.activityId() == null) {
            throw new BizException("活动ID不能为空");
        }
        return ApiResponse.success(pointLotteryService.draw(
            currentUserId(request),
            currentSchoolId(request, store),
            currentCampusId(request, store),
            body.activityId(),
            body.requestId()
        ));
    }

    @GetMapping("/lottery/my-records")
    public ApiResponse<List<Map<String, Object>>> myRecords(HttpServletRequest request) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(pointLotteryService.listMyDrawRecords(
            currentUserId(request),
            currentSchoolId(request, store),
            currentCampusId(request, store)
        ));
    }

    @GetMapping("/lottery/my-wins")
    public ApiResponse<List<Map<String, Object>>> myWins(HttpServletRequest request) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(pointLotteryService.listMyWinRecords(
            currentUserId(request),
            currentSchoolId(request, store),
            currentCampusId(request, store)
        ));
    }

    public record DrawRequest(Long activityId, String requestId) {
    }
}

