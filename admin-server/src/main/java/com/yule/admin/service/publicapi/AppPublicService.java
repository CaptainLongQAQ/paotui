package com.yule.admin.service.publicapi;

import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

public interface AppPublicService {

    Map<String, Object> uploadAvatar(String scheme, String serverName, int serverPort, MultipartFile file);
}

