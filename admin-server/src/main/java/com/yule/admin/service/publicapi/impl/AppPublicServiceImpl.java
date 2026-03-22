package com.yule.admin.service.publicapi.impl;

import com.yule.admin.common.BizException;
import com.yule.admin.service.publicapi.AppPublicService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AppPublicServiceImpl implements AppPublicService {

    @Override
    public Map<String, Object> uploadAvatar(String scheme, String serverName, int serverPort, MultipartFile file) {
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
            String baseUrl = scheme + "://" + serverName + ":" + serverPort;

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("path", filePath);
            data.put("url", baseUrl + filePath);
            return data;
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

