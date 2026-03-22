package com.yule.admin.service.order;

import com.yule.admin.dto.order.app.AppOrderCalcFeeRequestDTO;
import com.yule.admin.dto.order.app.AppOrderCommentRequestDTO;
import com.yule.admin.dto.order.app.AppOrderComplaintRequestDTO;
import com.yule.admin.dto.order.app.AppOrderCreateRequestDTO;
import com.yule.admin.dto.order.app.AppOrderPayCreateRequestDTO;
import com.yule.admin.security.AppSession;
import java.util.List;
import java.util.Map;

public interface AppOrderService {

    Map<String, Object> createConfig(AppSession session);

    Map<String, Object> calcFee(AppSession session, AppOrderCalcFeeRequestDTO body);

    Map<String, Object> createExpress(AppSession session, AppOrderCreateRequestDTO body);

    Map<String, Object> createTakeout(AppSession session, AppOrderCreateRequestDTO body);

    Map<String, Object> createBuy(AppSession session, AppOrderCreateRequestDTO body);

    Map<String, Object> createDelivery(AppSession session, AppOrderCreateRequestDTO body);

    Map<String, Object> createCustom(AppSession session, AppOrderCreateRequestDTO body);

    List<Map<String, Object>> myOrders(AppSession session, String status);

    Map<String, Object> orderDetail(AppSession session, Long orderId);

    List<Map<String, Object>> orderLogs(AppSession session, Long orderId);

    Map<String, Object> runnerContact(AppSession session, Long orderId);

    void cancelOrder(AppSession session, Long orderId);

    void confirmOrder(AppSession session, Long orderId);

    Map<String, Object> recreateOrder(AppSession session, Long orderId);

    Map<String, Object> payCreate(AppSession session, AppOrderPayCreateRequestDTO body);

    Map<String, Object> payResult(AppSession session, Long orderId);

    void cancelUnpaid(AppSession session, Long orderId);

    void comment(AppSession session, AppOrderCommentRequestDTO body);

    List<Map<String, Object>> myComments(AppSession session);

    Map<String, Object> complaint(AppSession session, AppOrderComplaintRequestDTO body);

    List<Map<String, Object>> myComplaints(AppSession session);

    Map<String, Object> complaintDetail(AppSession session, Long id);
}

