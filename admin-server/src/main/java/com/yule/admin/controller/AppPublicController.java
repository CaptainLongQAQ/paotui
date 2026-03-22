package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.service.publicapi.AppPublicService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/app/public")
public class AppPublicController {

    private final AppPublicService appPublicService;

    public AppPublicController(AppPublicService appPublicService) {
        this.appPublicService = appPublicService;
    }

    @PostMapping("/avatar/upload")
    public ApiResponse<Map<String, Object>> uploadAvatar(HttpServletRequest request,
                                                         @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(appPublicService.uploadAvatar(
            request.getScheme(),
            request.getServerName(),
            request.getServerPort(),
            file
        ));
    }
}

