import request from "@/utils/request";

export const getDashboardOverview = (params) =>
  request({ url: "/dashboard/overview", method: "get", params });
export const getOrderTrend = (params) =>
  request({ url: "/dashboard/order-trend", method: "get", params });
export const getRevenueTrend = (params) =>
  request({ url: "/dashboard/revenue-trend", method: "get", params });
export const getServiceDistribution = (params) =>
  request({ url: "/dashboard/service-distribution", method: "get", params });

export const getUserPage = (params) =>
  request({ url: "/users", method: "get", params });
export const getUserDetail = (id) =>
  request({ url: `/users/${id}`, method: "get" });
export const updateUserStatus = (id, status) =>
  request({ url: `/users/${id}/status`, method: "put", params: { status } });
export const updateUserBlacklist = (id, blacklisted) =>
  request({
    url: `/users/${id}/blacklist`,
    method: "put",
    params: { blacklisted },
  });

export const getRunnerApplyPage = (params) =>
  request({ url: "/runner-applies", method: "get", params });
export const getRunnerApplyDetail = (id) =>
  request({ url: `/runner-applies/${id}`, method: "get" });
export const approveRunnerApply = (id) =>
  request({ url: `/runner-applies/${id}/approve`, method: "post" });
export const rejectRunnerApply = (id, data) =>
  request({ url: `/runner-applies/${id}/reject`, method: "post", data });

export const getRunnerPage = (params) =>
  request({ url: "/runners", method: "get", params });
export const getRunnerCampuses = () =>
  request({ url: "/runners/campuses", method: "get" });
export const getRunnerDetail = (id) =>
  request({ url: `/runners/${id}`, method: "get" });
export const updateRunner = (id, data) =>
  request({ url: `/runners/${id}`, method: "put", data });
export const updateRunnerServiceStatus = (id, serviceStatus) =>
  request({
    url: `/runners/${id}/service-status`,
    method: "put",
    params: { serviceStatus },
  });
export const punishRunner = (id, data) =>
  request({ url: `/runners/${id}/punish`, method: "post", data });

export const getOrderPage = (params) =>
  request({ url: "/orders", method: "get", params });
export const getOrderDetail = (id) =>
  request({ url: `/orders/${id}`, method: "get" });
export const assignOrder = (id, data) =>
  request({ url: `/orders/${id}/assign`, method: "post", data });
export const cancelOrder = (id, data) =>
  request({ url: `/orders/${id}/cancel`, method: "post", data });
export const markOrderException = (id, data) =>
  request({ url: `/orders/${id}/exception`, method: "post", data });
export const exportOrders = (params) =>
  request({ url: "/orders/export", method: "get", params });

export const getComplaintPage = (params) =>
  request({ url: "/complaints", method: "get", params });
export const getComplaintDetail = (id) =>
  request({ url: `/complaints/${id}`, method: "get" });
export const handleComplaint = (id, data) =>
  request({ url: `/complaints/${id}/handle`, method: "post", data });
export const addComplaintLog = (id, data) =>
  request({ url: `/complaints/${id}/logs`, method: "post", data });

export const getPaymentPage = (params) =>
  request({ url: "/payments", method: "get", params });
export const getRefundPage = (params) =>
  request({ url: "/refunds", method: "get", params });
export const applyRefund = (data) =>
  request({ url: "/refunds/apply", method: "post", data });
export const getRunnerIncomePage = (params) =>
  request({ url: "/runner-incomes", method: "get", params });
export const getWithdrawPage = (params) =>
  request({ url: "/withdraws", method: "get", params });
export const approveWithdraw = (id) =>
  request({ url: `/withdraws/${id}/approve`, method: "post" });
export const rejectWithdraw = (id, data) =>
  request({ url: `/withdraws/${id}/reject`, method: "post", data });

export const getSchools = () => request({ url: "/schools", method: "get" });
export const createSchool = (data) =>
  request({ url: "/schools", method: "post", data });
export const updateSchool = (id, data) =>
  request({ url: `/schools/${id}`, method: "put", data });
export const deleteSchool = (id) =>
  request({ url: `/schools/${id}`, method: "delete" });

export const getCampuses = () => request({ url: "/campuses", method: "get" });
export const createCampus = (data) =>
  request({ url: "/campuses", method: "post", data });
export const updateCampus = (id, data) =>
  request({ url: `/campuses/${id}`, method: "put", data });
export const deleteCampus = (id) =>
  request({ url: `/campuses/${id}`, method: "delete" });

export const getAreas = () => request({ url: "/areas", method: "get" });
export const createArea = (data) => request({ url: "/areas", method: "post", data });
export const updateArea = (id, data) =>
  request({ url: `/areas/${id}`, method: "put", data });
export const deleteArea = (id) =>
  request({ url: `/areas/${id}`, method: "delete" });

export const getBuildings = () =>
  request({ url: "/buildings", method: "get" });
export const createBuilding = (data) =>
  request({ url: "/buildings", method: "post", data });
export const updateBuilding = (id, data) =>
  request({ url: `/buildings/${id}`, method: "put", data });
export const deleteBuilding = (id) =>
  request({ url: `/buildings/${id}`, method: "delete" });

export const getServiceTypes = () =>
  request({ url: "/service-types", method: "get" });
export const createServiceType = (data) =>
  request({ url: "/service-types", method: "post", data });
export const updateServiceType = (id, data) =>
  request({ url: `/service-types/${id}`, method: "put", data });
export const deleteServiceType = (id) =>
  request({ url: `/service-types/${id}`, method: "delete" });

export const getPricingRules = () =>
  request({ url: "/pricing-rules", method: "get" });
export const createPricingRule = (data) =>
  request({ url: "/pricing-rules", method: "post", data });
export const updatePricingRule = (id, data) =>
  request({ url: `/pricing-rules/${id}`, method: "put", data });
export const deletePricingRule = (id) =>
  request({ url: `/pricing-rules/${id}`, method: "delete" });

export const getNotices = () => request({ url: "/notices", method: "get" });
export const createNotice = (data) =>
  request({ url: "/notices", method: "post", data });
export const updateNotice = (id, data) =>
  request({ url: `/notices/${id}`, method: "put", data });
export const deleteNotice = (id) =>
  request({ url: `/notices/${id}`, method: "delete" });

export const getBanners = () => request({ url: "/banners", method: "get" });
export const createBanner = (data) =>
  request({ url: "/banners", method: "post", data });
export const updateBanner = (id, data) =>
  request({ url: `/banners/${id}`, method: "put", data });
export const deleteBanner = (id) =>
  request({ url: `/banners/${id}`, method: "delete" });

export const getCouponTemplates = (params) =>
  request({ url: "/coupon-templates", method: "get", params });
export const getCouponTemplateDetail = (id) =>
  request({ url: `/coupon-templates/${id}`, method: "get" });
export const checkCouponTemplateName = (params) =>
  request({ url: "/coupon-templates/check-name", method: "get", params });
export const createCouponTemplate = (data) =>
  request({ url: "/coupon-templates", method: "post", data });
export const updateCouponTemplate = (id, data) =>
  request({ url: `/coupon-templates/${id}`, method: "put", data });
export const deleteCouponTemplate = (id, params) =>
  request({ url: `/coupon-templates/${id}`, method: "delete", params });
export const batchDeleteCouponTemplates = (data) =>
  request({ url: "/coupon-templates/batch-delete", method: "post", data });
export const exportCouponTemplates = (params) =>
  request({ url: "/coupon-templates/export", method: "get", params });
export const previewCouponIssue = (id, data) =>
  request({ url: `/coupon-templates/${id}/issue/preview`, method: "post", data });
export const issueCouponTemplate = (id, data) =>
  request({ url: `/coupon-templates/${id}/issue`, method: "post", data });
export const getCouponIssueLogs = (params) =>
  request({ url: "/coupon-templates/issue-logs", method: "get", params });
export const getCouponIssueLogDetail = (id) =>
  request({ url: `/coupon-templates/issue-logs/${id}`, method: "get" });
export const retryCouponIssue = (id) =>
  request({ url: `/coupon-templates/issue-logs/${id}/retry`, method: "post" });
export const searchCouponUsers = (params) =>
  request({ url: "/coupon-templates/users/search", method: "get", params });
export const getUserCouponPage = (params) =>
  request({ url: "/coupon-users", method: "get", params });
export const exportUserCoupons = (params) =>
  request({ url: "/coupon-users/export", method: "get", params });

export const getLotteryActivities = (params) =>
  request({ url: "/lottery/activities", method: "get", params });
export const createLotteryActivity = (data) =>
  request({ url: "/lottery/activities", method: "post", data });
export const updateLotteryActivity = (id, data) =>
  request({ url: `/lottery/activities/${id}`, method: "put", data });
export const deleteLotteryActivity = (id) =>
  request({ url: `/lottery/activities/${id}`, method: "delete" });

export const getLotteryPrizes = (params) =>
  request({ url: "/lottery/prizes", method: "get", params });
export const createLotteryPrize = (data) =>
  request({ url: "/lottery/prizes", method: "post", data });
export const updateLotteryPrize = (id, data) =>
  request({ url: `/lottery/prizes/${id}`, method: "put", data });
export const deleteLotteryPrize = (id) =>
  request({ url: `/lottery/prizes/${id}`, method: "delete" });

export const getLotteryDrawRecords = (params) =>
  request({ url: "/lottery/draw-records", method: "get", params });
export const getPointLedgerPage = (params) =>
  request({ url: "/lottery/point-ledgers", method: "get", params });
export const manualAdjustPoints = (data) =>
  request({ url: "/lottery/points/manual-adjust", method: "post", data });
export const getPointRules = () =>
  request({ url: "/lottery/rules", method: "get" });
export const updatePointRules = (data) =>
  request({ url: "/lottery/rules", method: "put", data });

export const getAdminPage = (params) =>
  request({ url: "/system/admins", method: "get", params });
export const createAdmin = (data) =>
  request({ url: "/system/admins", method: "post", data });
export const updateAdmin = (id, data) =>
  request({ url: `/system/admins/${id}`, method: "put", data });
export const assignAdminRoles = (id, data) =>
  request({ url: `/system/admins/${id}/roles`, method: "put", data });

export const getRoles = () => request({ url: "/system/roles", method: "get" });
export const createRole = (data) =>
  request({ url: "/system/roles", method: "post", data });
export const getRoleMenus = (id) =>
  request({ url: `/system/roles/${id}/menus`, method: "get" });
export const assignRoleMenus = (id, data) =>
  request({ url: `/system/roles/${id}/menus`, method: "put", data });

export const getMenus = () => request({ url: "/system/menus/tree", method: "get" });
export const getOperLogPage = (params) =>
  request({ url: "/system/oper-logs", method: "get", params });
export const getLoginLogPage = (params) =>
  request({ url: "/system/login-logs", method: "get", params });
export const getParams = () => request({ url: "/system/params", method: "get" });
export const updateParams = (data) =>
  request({ url: "/system/params", method: "put", data });
export const getMessageTemplates = () =>
  request({ url: "/system/message-templates", method: "get" });
export const createMessageTemplate = (data) =>
  request({ url: "/system/message-templates", method: "post", data });
export const updateMessageTemplate = (id, data) =>
  request({ url: `/system/message-templates/${id}`, method: "put", data });

export const updatePassword = (data) =>
  request({ url: "/auth/password", method: "put", data });
