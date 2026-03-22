package com.yule.admin.service.point;

import com.yule.admin.security.AppSession;
import java.util.List;
import java.util.Map;

public interface AppPointService {

    Map<String, Object> overview(AppSession session);

    List<Map<String, Object>> records(AppSession session, int pageNum, int pageSize);

    Map<String, Object> signInStatus(AppSession session);

    Map<String, Object> signIn(AppSession session);

    List<Map<String, Object>> signInRecords(AppSession session, int limit);
}

