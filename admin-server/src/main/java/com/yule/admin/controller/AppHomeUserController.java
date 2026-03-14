package com.yule.admin.controller;

import com.yule.admin.common.ApiResponse;
import com.yule.admin.common.BizException;
import com.yule.admin.service.PointLotteryService;
import com.yule.admin.store.InMemoryDataStore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app")
@Validated
public class AppHomeUserController extends BaseAppController {

    private final InMemoryDataStore store;
    private final PointLotteryService pointLotteryService;

    public AppHomeUserController(InMemoryDataStore store, PointLotteryService pointLotteryService) {
        this.store = store;
        this.pointLotteryService = pointLotteryService;
    }

    @GetMapping("/home/index")
    public ApiResponse<Map<String, Object>> home(HttpServletRequest request) {
        Long userId = currentUserId(request);
        Map<String, Object> user = currentUser(request, store);

        List<Map<String, Object>> banners = store.listBanners().stream()
            .filter(item -> active(item, store))
            .sorted((a, b) -> Integer.compare(store.toInt(a.get("sortNo")), store.toInt(b.get("sortNo"))))
            .map(this::miniBanner)
            .toList();
        List<Map<String, Object>> notices = store.listNotices().stream()
            .filter(item -> active(item, store))
            .sorted((a, b) -> store.toLocalDateTime(b.get("publishTime")).compareTo(store.toLocalDateTime(a.get("publishTime"))))
            .limit(5)
            .map(this::miniNotice)
            .toList();
        List<Map<String, Object>> serviceTypes = store.listServiceTypes().stream()
            .filter(item -> active(item, store))
            .sorted((a, b) -> Integer.compare(store.toInt(a.get("sortNo")), store.toInt(b.get("sortNo"))))
            .map(this::miniServiceType)
            .toList();

        long processingOrders = store.listOrders().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> List.of("WAIT_PAY", "WAIT_ACCEPT", "ACCEPTED", "IN_PROGRESS", "WAIT_CONFIRM", "AFTER_SALE").contains(String.valueOf(item.get("orderStatus"))))
            .count();
        long coupons = currentUserCoupons(userId).stream().filter(item -> "UNUSED".equals(item.get("status"))).count();
        int points = 0;

        Long campusId = store.toLong(user.get("campusId"));
        Map<String, Object> campus = store.listCampuses().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        Long schoolId = campus == null ? null : store.toLong(campus.get("schoolId"));
        Map<String, Object> school = schoolId == null ? null : store.schoolById(schoolId);
        if (schoolId != null && campusId != null) {
            points = store.toInt(pointLotteryService.overview(userId, schoolId, campusId).get("availablePoints"));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("banners", banners);
        data.put("notices", notices);
        data.put("serviceTypes", serviceTypes);
        data.put("school", school == null ? Map.of() : Map.of("id", school.get("id"), "name", school.get("schoolName"), "code", school.get("schoolCode")));
        data.put("campus", campus == null ? Map.of() : Map.of("id", campus.get("id"), "name", campus.get("campusName"), "schoolId", campus.get("schoolId")));
        data.put("selectionCompleted", schoolId != null && campusId != null);
        data.put("stats", Map.of("processingOrders", processingOrders, "coupons", coupons, "points", points));
        return ApiResponse.success(data);
    }

    @GetMapping("/base/schools")
    public ApiResponse<List<Map<String, Object>>> schools() {
        return ApiResponse.success(store.listSchools().stream()
            .filter(item -> active(item, store))
            .map(item -> Map.of("id", item.get("id"), "code", item.get("schoolCode"), "name", item.get("schoolName")))
            .toList());
    }

    @GetMapping("/base/campuses")
    public ApiResponse<List<Map<String, Object>>> campuses(@RequestParam(required = false) Long schoolId) {
        return ApiResponse.success(store.listCampuses().stream()
            .filter(item -> active(item, store))
            .filter(item -> schoolId == null || Objects.equals(store.toLong(item.get("schoolId")), schoolId))
            .map(item -> {
                Map<String, Object> campus = new LinkedHashMap<>();
                campus.put("id", item.get("id"));
                campus.put("schoolId", item.get("schoolId"));
                campus.put("name", item.get("campusName"));
                campus.put("cityName", item.get("cityName"));
                return campus;
            })
            .toList());
    }

    @GetMapping("/base/areas")
    public ApiResponse<List<Map<String, Object>>> areas(@RequestParam(required = false) Long campusId) {
        return ApiResponse.success(store.listAreas().stream()
            .filter(item -> active(item, store))
            .filter(item -> campusId == null || Objects.equals(store.toLong(item.get("campusId")), campusId))
            .sorted((a, b) -> Integer.compare(store.toInt(a.get("sortNo")), store.toInt(b.get("sortNo"))))
            .map(item -> Map.of("id", item.get("id"), "campusId", item.get("campusId"), "name", item.get("areaName"), "type", item.get("areaType")))
            .toList());
    }

    @GetMapping("/base/buildings")
    public ApiResponse<List<Map<String, Object>>> buildings(@RequestParam(required = false) Long campusId,
                                                            @RequestParam(required = false) Long areaId) {
        return ApiResponse.success(store.listBuildings().stream()
            .filter(item -> active(item, store))
            .filter(item -> campusId == null || Objects.equals(store.toLong(item.get("campusId")), campusId))
            .filter(item -> areaId == null || Objects.equals(store.toLong(item.get("areaId")), areaId))
            .map(item -> {
                Map<String, Object> building = new LinkedHashMap<>();
                building.put("id", item.get("id"));
                building.put("campusId", item.get("campusId"));
                building.put("areaId", item.get("areaId"));
                building.put("name", item.get("buildingName"));
                building.put("type", item.get("buildingType"));
                building.put("addressDetail", item.get("addressDetail"));
                return building;
            })
            .toList());
    }

    @GetMapping("/base/service-types")
    public ApiResponse<List<Map<String, Object>>> serviceTypes() {
        return ApiResponse.success(store.listServiceTypes().stream().filter(item -> active(item, store)).map(this::miniServiceType).toList());
    }

    @GetMapping("/base/notices")
    public ApiResponse<List<Map<String, Object>>> notices() {
        return ApiResponse.success(store.listNotices().stream().filter(item -> active(item, store)).map(this::miniNotice).toList());
    }

    @GetMapping("/base/notices/{id}")
    public ApiResponse<Map<String, Object>> noticeDetail(@PathVariable Long id) {
        return ApiResponse.success(miniNotice(store.getById("mkt_notice", id, "公告")));
    }

    @GetMapping("/user/profile")
    public ApiResponse<Map<String, Object>> profile(HttpServletRequest request) {
        Map<String, Object> user = currentUser(request, store);
        Long campusId = store.toLong(user.get("campusId"));
        Map<String, Object> campus = store.listCampuses().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("id")), campusId))
            .findFirst()
            .orElse(null);
        Long schoolId = campus == null ? null : store.toLong(campus.get("schoolId"));
        Map<String, Object> school = schoolId == null ? null : store.schoolById(schoolId);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.get("id"));
        data.put("nickname", user.get("nickname"));
        data.put("avatarUrl", user.get("avatarUrl"));
        data.put("phone", user.get("phone"));
        data.put("gender", user.get("gender"));
        data.put("schoolId", schoolId);
        data.put("schoolName", school == null ? null : school.get("schoolName"));
        data.put("campusId", campusId);
        data.put("campusName", campus == null ? null : campus.get("campusName"));
        data.put("selectionCompleted", schoolId != null && campusId != null);
        data.put("status", user.get("status"));
        data.put("runnerStatus", resolveRunnerStatus(currentUserId(request)));
        data.put("addressCount", store.listUserAddresses().stream().filter(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request))).count());
        int pointBalance = 0;
        if (schoolId != null && campusId != null) {
            pointBalance = store.toInt(pointLotteryService.overview(currentUserId(request), schoolId, campusId).get("availablePoints"));
        }
        data.put("pointBalance", pointBalance);
        return ApiResponse.success(data);
    }

    @PutMapping("/user/profile")
    public ApiResponse<Map<String, Object>> updateProfile(HttpServletRequest request, @RequestBody UpdateProfileRequest body) {
        Map<String, Object> user = currentUser(request, store);
        if (body.nickname() != null && !body.nickname().isBlank()) {
            user.put("nickname", body.nickname());
        }
        if (body.phone() != null && !body.phone().isBlank()) {
            user.put("phone", body.phone());
        }
        if (body.gender() != null) {
            user.put("gender", body.gender());
        }
        if (body.avatarUrl() != null) {
            user.put("avatarUrl", body.avatarUrl());
        }
        if (body.campusId() != null) {
            Long targetCampusId = body.campusId();
            Long targetSchoolId = store.schoolIdByCampusId(targetCampusId);
            if (targetSchoolId == null) {
                throw new BizException("校区不存在");
            }
            user.put("campusId", targetCampusId);
        }
        user.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_user", currentUserId(request), user);
        return profile(request);
    }

    @PutMapping("/user/select-campus")
    public ApiResponse<Map<String, Object>> selectCampus(HttpServletRequest request, @RequestBody SelectCampusRequest body) {
        if (body.schoolId() == null || body.campusId() == null) {
            throw new BizException("学校和校区不能为空");
        }
        ensureCampusInSchool(store, body.schoolId(), body.campusId());
        Map<String, Object> user = currentUser(request, store);
        user.put("campusId", body.campusId());
        user.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_user", currentUserId(request), user);
        return profile(request);
    }

    @GetMapping("/user/addresses")
    public ApiResponse<List<Map<String, Object>>> addresses(HttpServletRequest request) {
        return ApiResponse.success(store.listUserAddresses().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request)))
            .filter(item -> !Integer.valueOf(1).equals(store.toInt(item.get("deleted"))))
            .sorted((a, b) -> Integer.compare(store.toInt(b.get("isDefault")), store.toInt(a.get("isDefault"))))
            .map(this::miniAddress)
            .toList());
    }

    @PostMapping("/user/addresses")
    public ApiResponse<Map<String, Object>> createAddress(HttpServletRequest request, @RequestBody AddressRequest body) {
        Map<String, Object> user = currentUser(request, store);
        Long campusId = body.campusId() != null ? body.campusId() : store.toLong(user.get("campusId"));
        Long schoolId = store.schoolIdByCampusId(campusId);
        if (schoolId == null) {
            throw new BizException("请先选择学校和校区");
        }
        Map<String, Object> building = resolveOrCreateBuilding(campusId, body.building());
        boolean makeDefault = store.listUserAddresses().stream().noneMatch(item -> Objects.equals(store.toLong(item.get("userId")), currentUserId(request)) && store.toInt(item.get("isDefault")) == 1);
        if (makeDefault) {
            clearDefaultAddress(currentUserId(request));
        }
        Map<String, Object> created = store.insertRecord("usr_user_address", store.record(
            "userId", currentUserId(request),
            "campusId", campusId,
            "areaId", building.get("areaId"),
            "buildingId", building.get("id"),
            "roomNo", body.detail(),
            "contactName", body.name(),
            "contactPhone", body.phone(),
            "tagName", body.tag(),
            "isDefault", makeDefault ? 1 : 0,
            "detailAddress", body.detail(),
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
        return ApiResponse.success(miniAddress(created));
    }

    @PutMapping("/user/addresses/{id}")
    public ApiResponse<Map<String, Object>> updateAddress(HttpServletRequest request, @PathVariable Long id, @RequestBody AddressRequest body) {
        Map<String, Object> address = ownedAddress(id, currentUserId(request));
        Long campusId = body.campusId() != null ? body.campusId() : store.toLong(address.get("campusId"));
        if (store.schoolIdByCampusId(campusId) == null) {
            throw new BizException("校区不存在");
        }
        Map<String, Object> building = resolveOrCreateBuilding(campusId, body.building());
        address.put("campusId", campusId);
        address.put("areaId", building.get("areaId"));
        address.put("buildingId", building.get("id"));
        address.put("roomNo", body.detail());
        address.put("contactName", body.name());
        address.put("contactPhone", body.phone());
        address.put("tagName", body.tag());
        address.put("detailAddress", body.detail());
        address.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_user_address", id, address);
        return ApiResponse.success(miniAddress(address));
    }

    @DeleteMapping("/user/addresses/{id}")
    public ApiResponse<Void> deleteAddress(HttpServletRequest request, @PathVariable Long id) {
        ownedAddress(id, currentUserId(request));
        store.deleteRecord("usr_user_address", id);
        return ApiResponse.success(null);
    }

    @PutMapping("/user/addresses/{id}/default")
    public ApiResponse<Void> setDefaultAddress(HttpServletRequest request, @PathVariable Long id) {
        ownedAddress(id, currentUserId(request));
        clearDefaultAddress(currentUserId(request));
        Map<String, Object> address = store.getById("usr_user_address", id, "地址");
        address.put("isDefault", 1);
        address.put("updatedTime", LocalDateTime.now());
        store.updateRecord("usr_user_address", id, address);
        return ApiResponse.success(null);
    }

    @GetMapping("/coupon/my")
    public ApiResponse<List<Map<String, Object>>> myCoupons(HttpServletRequest request) {
        ensureStarterCouponForUser(currentUserId(request));
        return ApiResponse.success(currentUserCoupons(currentUserId(request)));
    }

    @PostMapping("/coupon/receive/{templateId}")
    public ApiResponse<Map<String, Object>> receiveCoupon(HttpServletRequest request, @PathVariable Long templateId) {
        Map<String, Object> template = store.getById("mkt_coupon_template", templateId, "优惠券模板");
        LocalDateTime expireTime = store.toLocalDateTime(template.get("validEndTime"));
        if (expireTime == null) {
            expireTime = LocalDateTime.now().plusDays(30);
        }
        Map<String, Object> created = store.insertRecord("mkt_user_coupon", store.record(
            "couponTemplateId", templateId,
            "userId", currentUserId(request),
            "couponCode", store.nextCode("CPN"),
            "status", 0,
            "receiveTime", LocalDateTime.now(),
            "useTime", null,
            "expireTime", expireTime,
            "orderId", null,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now()
        ));
        return ApiResponse.success(miniCoupon(created, template));
    }

    @GetMapping("/coupon/available")
    public ApiResponse<List<Map<String, Object>>> availableCoupons(HttpServletRequest request,
                                                                   @RequestParam(required = false) Double amount) {
        return ApiResponse.success(currentUserCoupons(currentUserId(request)).stream()
            .filter(item -> "UNUSED".equals(item.get("status")))
            .filter(item -> amount == null || toDouble(item.get("threshold")) <= amount)
            .toList());
    }

    @GetMapping("/message/list")
    public ApiResponse<List<Map<String, Object>>> messages(HttpServletRequest request) {
        ensureStarterMessages(currentUserId(request));
        return ApiResponse.success(store.listTable("sys_message").stream()
            .filter(item -> Objects.equals(store.toLong(item.get("receiverUserId")), currentUserId(request)))
            .sorted((a, b) -> store.toLocalDateTime(b.get("createdTime")).compareTo(store.toLocalDateTime(a.get("createdTime"))))
            .map(this::miniMessage)
            .toList());
    }

    @PutMapping("/message/{id}/read")
    public ApiResponse<Void> readMessage(HttpServletRequest request, @PathVariable Long id) {
        Map<String, Object> message = store.getById("sys_message", id, "消息");
        if (!Objects.equals(store.toLong(message.get("receiverUserId")), currentUserId(request))) {
            throw new BizException(403, "无权操作该消息");
        }
        message.put("readStatus", 1);
        message.put("readTime", LocalDateTime.now());
        store.updateRecord("sys_message", id, message);
        return ApiResponse.success(null);
    }

    private void ensureStarterCouponForUser(Long userId) {
        if (store.listTable("mkt_user_coupon").stream().noneMatch(item -> Objects.equals(store.toLong(item.get("userId")), userId))) {
            Map<String, Object> template = store.listCouponTemplates().stream().filter(item -> active(item, store)).findFirst().orElse(null);
            if (template != null) {
                LocalDateTime expireTime = store.toLocalDateTime(template.get("validEndTime"));
                if (expireTime == null) {
                    expireTime = LocalDateTime.now().plusDays(30);
                }
                store.insertRecord("mkt_user_coupon", store.record(
                    "couponTemplateId", template.get("id"),
                    "userId", userId,
                    "couponCode", store.nextCode("CPN"),
                    "status", 0,
                    "receiveTime", LocalDateTime.now(),
                    "useTime", null,
                    "expireTime", expireTime,
                    "orderId", null,
                    "createdTime", LocalDateTime.now(),
                    "updatedTime", LocalDateTime.now()
                ));
            }
        }
    }

    private void ensureStarterMessages(Long userId) {
        if (store.listTable("sys_message").stream().noneMatch(item -> Objects.equals(store.toLong(item.get("receiverUserId")), userId))) {
            store.insertRecord("sys_message", store.record(
                "receiverUserId", userId,
                "receiverRole", "student",
                "messageType", "公告",
                "title", "欢迎使用校园跑腿",
                "content", "小程序前后端已接通，可直接走学生端与跑腿员端主流程。",
                "bizId", null,
                "bizType", null,
                "readStatus", 0,
                "readTime", null,
                "createdTime", LocalDateTime.now()
            ));
        }
    }

    private List<Map<String, Object>> currentUserCoupons(Long userId) {
        return store.listTable("mkt_user_coupon").stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .map(item -> {
                Map<String, Object> template = store.listCouponTemplates().stream()
                    .filter(tpl -> Objects.equals(store.toLong(tpl.get("id")), store.toLong(item.get("couponTemplateId"))))
                    .findFirst()
                    .orElse(null);
                return miniCoupon(item, template);
            })
            .toList();
    }

    private Map<String, Object> resolveOrCreateBuilding(Long campusId, String buildingName) {
        if (buildingName == null || buildingName.isBlank()) {
            throw new BizException("楼栋不能为空");
        }
        Map<String, Object> existed = resolveBuildingByText(buildingName, campusId);
        if (existed != null) {
            return existed;
        }
        Map<String, Object> area = store.listAreas().stream()
            .filter(item -> active(item, store))
            .filter(item -> Objects.equals(store.toLong(item.get("campusId")), campusId))
            .findFirst()
            .orElseGet(() -> store.insertRecord("base_area", store.record(
                "campusId", campusId,
                "areaCode", store.nextCode("AREA"),
                "areaName", "默认区域",
                "areaType", "宿舍",
                "sortNo", 99,
                "status", 1,
                "createdTime", LocalDateTime.now(),
                "updatedTime", LocalDateTime.now(),
                "deleted", 0
            )));
        return store.insertRecord("base_building", store.record(
            "campusId", campusId,
            "areaId", area.get("id"),
            "buildingCode", store.nextCode("BLD"),
            "buildingName", buildingName,
            "buildingType", "宿舍楼",
            "floorCount", 6,
            "addressDetail", buildingName,
            "lng", null,
            "lat", null,
            "status", 1,
            "createdTime", LocalDateTime.now(),
            "updatedTime", LocalDateTime.now(),
            "deleted", 0
        ));
    }

    private Map<String, Object> resolveBuildingByText(String text, Long campusId) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String keyword = text.trim().toLowerCase(Locale.ROOT);
        return store.listBuildings().stream()
            .filter(item -> active(item, store))
            .filter(item -> campusId == null || Objects.equals(store.toLong(item.get("campusId")), campusId))
            .filter(item -> String.valueOf(item.get("buildingName")).toLowerCase(Locale.ROOT).contains(keyword)
                || keyword.contains(String.valueOf(item.get("buildingName")).toLowerCase(Locale.ROOT)))
            .findFirst()
            .orElse(null);
    }

    private void clearDefaultAddress(Long userId) {
        store.listUserAddresses().stream()
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .filter(item -> store.toInt(item.get("isDefault")) == 1)
            .forEach(item -> {
                item.put("isDefault", 0);
                item.put("updatedTime", LocalDateTime.now());
                store.updateRecord("usr_user_address", store.toLong(item.get("id")), item);
            });
    }

    private Map<String, Object> ownedAddress(Long id, Long userId) {
        Map<String, Object> address = store.getById("usr_user_address", id, "地址");
        if (!Objects.equals(store.toLong(address.get("userId")), userId)) {
            throw new BizException(403, "无权操作该地址");
        }
        return address;
    }

    private Map<String, Object> miniBanner(Map<String, Object> item) {
        return Map.of("id", item.get("id"), "title", item.get("title"), "imageUrl", item.get("imageUrl"), "linkType", item.get("linkType"), "linkValue", item.get("linkValue"));
    }

    private Map<String, Object> miniNotice(Map<String, Object> item) {
        return Map.of("id", item.get("id"), "title", item.get("title"), "content", item.get("content"), "noticeType", item.get("noticeType"), "publishTime", item.get("publishTime"));
    }

    private Map<String, Object> miniServiceType(Map<String, Object> item) {
        String code = String.valueOf(item.get("serviceCode")).toLowerCase(Locale.ROOT);
        Map<String, String> iconMap = Map.of("express", "取", "takeout", "拿", "buy", "买", "delivery", "送", "custom", "跑");
        String icon = iconMap.getOrDefault(code, "服");
        return Map.of("id", item.get("id"), "key", code, "name", item.get("serviceName"), "icon", icon, "iconText", icon, "desc", item.get("description") == null ? "校园即时服务" : item.get("description"));
    }

    private Map<String, Object> miniAddress(Map<String, Object> item) {
        Map<String, Object> building = store.listBuildings().stream().filter(row -> Objects.equals(store.toLong(row.get("id")), store.toLong(item.get("buildingId")))).findFirst().orElse(null);
        return Map.of(
            "id", item.get("id"),
            "name", item.get("contactName"),
            "phone", item.get("contactPhone"),
            "campusId", item.get("campusId"),
            "buildingId", item.get("buildingId"),
            "building", building == null ? item.getOrDefault("detailAddress", "未设置楼栋") : building.get("buildingName"),
            "detail", item.get("detailAddress") == null ? "" : item.get("detailAddress"),
            "tag", item.get("tagName") == null ? "" : item.get("tagName"),
            "isDefault", store.toInt(item.get("isDefault")) == 1
        );
    }

    private Map<String, Object> miniCoupon(Map<String, Object> coupon, Map<String, Object> template) {
        String status = switch (store.toInt(coupon.get("status"))) {
            case 1 -> "USED";
            case 2 -> "EXPIRED";
            default -> "UNUSED";
        };
        return Map.of(
            "id", coupon.get("id"),
            "templateId", coupon.get("couponTemplateId"),
            "couponCode", coupon.get("couponCode"),
            "title", template == null ? "优惠券" : template.get("couponName"),
            "amount", template == null ? 0D : template.get("discountAmount"),
            "threshold", template == null ? 0D : template.get("thresholdAmount"),
            "status", status,
            "expireTime", coupon.get("expireTime")
        );
    }

    private Map<String, Object> miniMessage(Map<String, Object> item) {
        return Map.of("id", item.get("id"), "title", item.get("title"), "content", item.get("content"), "readStatus", item.get("readStatus"), "createdTime", item.get("createdTime"));
    }

    private String resolveRunnerStatus(Long userId) {
        Map<String, Object> runnerProfile = store.listRunners().stream()
            .filter(item -> active(item, store))
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .findFirst()
            .orElse(null);
        if (runnerProfile != null && store.toInt(runnerProfile.get("authStatus")) == 1) {
            return "APPROVED";
        }
        Map<String, Object> apply = store.listRunnerApplies().stream()
            .filter(item -> !Integer.valueOf(1).equals(store.toInt(item.get("deleted"))))
            .filter(item -> Objects.equals(store.toLong(item.get("userId")), userId))
            .reduce((left, right) -> right)
            .orElse(null);
        if (apply == null) {
            return "NOT_APPLIED";
        }
        return switch (store.toInt(apply.get("status"))) {
            case 1 -> "APPROVED";
            case 2 -> "REJECTED";
            default -> "PENDING";
        };
    }

    private double toDouble(Object value) {
        return value == null ? 0D : Double.parseDouble(String.valueOf(value));
    }

    public record UpdateProfileRequest(String nickname, String phone, Integer gender, String avatarUrl, Long campusId) {
    }

    public record SelectCampusRequest(Long schoolId, Long campusId) {
    }

    public record AddressRequest(@NotBlank(message = "联系人不能为空") String name,
                                 @NotBlank(message = "手机号不能为空") String phone,
                                 @NotBlank(message = "楼栋不能为空") String building,
                                 @NotBlank(message = "详细地址不能为空") String detail,
                                 String tag,
                                 Long campusId) {
    }
}
