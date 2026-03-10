package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/app/public")
public class AppPublicController {

    @PostMapping("/avatar/upload")
    public ApiResponse<Map<String, Object>> uploadAvatar(HttpServletRequest request,
                                                         @RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请先选择头像图片");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BizException("仅支持上传图片文件");
        }
        try {
            Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "avatar");
            Files.createDirectories(uploadDir);
            String extension = resolveExtension(file.getOriginalFilename(), contentType);
            String fileName = UUID.randomUUID().toString().replace("-", "") + extension;
            Path target = uploadDir.resolve(fileName);
            file.transferTo(target);

            String filePath = "/uploads/avatar/" + fileName;
            String baseUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("path", filePath);
            data.put("url", baseUrl + filePath);
            return ApiResponse.success(data);
        } catch (IOException exception) {
            throw new BizException("头像上传失败：" + exception.getMessage());
        }
    }

    private String resolveExtension(String originalFilename, String contentType) {
        if (StringUtils.hasText(originalFilename) && originalFilename.contains(".")) {
            return originalFilename.substring(originalFilename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        }
        if (contentType == null) {
            return ".png";
        }
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".png";
        };
    }
}