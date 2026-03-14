package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.store.InMemoryDataStore;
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

    private final InMemoryDataStore store;
    private final PointLotteryService pointLotteryService;

    public AppPointController(InMemoryDataStore store, PointLotteryService pointLotteryService) {
        this.store = store;
        this.pointLotteryService = pointLotteryService;
    }

    @GetMapping("/points/overview")
    public ApiResponse<Map<String, Object>> overview(HttpServletRequest request) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(pointLotteryService.overview(
            currentUserId(request),
            currentSchoolId(request, store),
            currentCampusId(request, store)
        ));
    }

    @GetMapping("/points/records")
    public ApiResponse<List<Map<String, Object>>> records(HttpServletRequest request,
                                                          @RequestParam(defaultValue = "1") int pageNum,
                                                          @RequestParam(defaultValue = "20") int pageSize) {
        requireSchoolCampusSelected(request, store);
        List<Map<String, Object>> all = pointLotteryService.listPointRecords(
            currentUserId(request),
            currentSchoolId(request, store),
            currentCampusId(request, store)
        );
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = Math.max(pageSize, 1);
        int from = Math.min((safePageNum - 1) * safePageSize, all.size());
        int to = Math.min(from + safePageSize, all.size());
        return ApiResponse.success(all.subList(from, to));
    }

    @GetMapping("/signin/status")
    public ApiResponse<Map<String, Object>> signInStatus(HttpServletRequest request) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(pointLotteryService.signInStatus(
            currentUserId(request),
            currentSchoolId(request, store),
            currentCampusId(request, store)
        ));
    }

    @PostMapping("/signin")
    public ApiResponse<Map<String, Object>> signIn(HttpServletRequest request) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(pointLotteryService.signIn(
            currentUserId(request),
            currentSchoolId(request, store),
            currentCampusId(request, store)
        ));
    }

    @GetMapping("/signin/records")
    public ApiResponse<List<Map<String, Object>>> signInRecords(HttpServletRequest request,
                                                                @RequestParam(defaultValue = "7") int limit) {
        requireSchoolCampusSelected(request, store);
        return ApiResponse.success(pointLotteryService.listSignInRecords(
            currentUserId(request),
            currentSchoolId(request, store),
            currentCampusId(request, store),
            limit
        ));
    }
}
