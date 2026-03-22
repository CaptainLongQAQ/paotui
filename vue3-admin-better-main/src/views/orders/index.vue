<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="订单号">
          <el-input v-model="query.orderNo" clearable placeholder="请输入订单号" />
        </el-form-item>
        <el-form-item label="用户手机号">
          <el-input v-model="query.userPhone" clearable placeholder="请输入用户手机号" />
        </el-form-item>
        <el-form-item label="跑腿员手机号">
          <el-input v-model="query.runnerPhone" clearable placeholder="请输入跑腿员手机号" />
        </el-form-item>
        <el-form-item label="订单状态">
          <el-select v-model="query.orderStatus" clearable placeholder="请选择订单状态" style="width: 160px">
            <el-option
              v-for="item in orderStatusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="支付状态">
          <el-select v-model="query.payStatus" clearable style="width: 140px">
            <el-option label="未支付" :value="0" />
            <el-option label="已支付" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isSuperAdmin" label="学校">
          <el-select v-model="query.schoolId" clearable placeholder="全部学校" style="width: 180px">
            <el-option
              v-for="item in schoolOptions"
              :key="item.id"
              :label="item.schoolName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-space>
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
            <el-button @click="handleExport">导出</el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="tableData" border>
        <el-table-column prop="orderNo" label="订单号" min-width="170" />
        <el-table-column prop="serviceName" label="服务类型" min-width="120" />
        <el-table-column prop="userPhone" label="用户手机号" min-width="140" />
        <el-table-column prop="runnerPhone" label="跑腿员手机号" min-width="140" />
        <el-table-column prop="orderStatus" label="订单状态" min-width="120">
          <template #default="scope">
            <el-tag :type="getOrderStatusTagType(scope.row.orderStatus)">
              {{ formatOrderStatus(scope.row.orderStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="payStatus" label="支付状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.payStatus === 1 ? 'success' : 'warning'">
              {{ scope.row.payStatus === 1 ? "已支付" : "未支付" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="payAmount" label="金额" min-width="100">
          <template #default="scope">{{ formatMoney(scope.row.payAmount) }}</template>
        </el-table-column>
        <el-table-column prop="createdTime" label="创建时间" min-width="170">
          <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="260">
          <template #default="scope">
            <el-space wrap>
              <el-button link type="primary" @click="showDetail(scope.row.id)">详情</el-button>
              <el-button link type="success" @click="openAssignDialog(scope.row)">派单</el-button>
              <el-button link type="danger" @click="openCancelDialog(scope.row)">取消</el-button>
              <el-button link type="warning" @click="openExceptionDialog(scope.row)">异常标记</el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          background
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="loadData"
          @size-change="handleSearch"
        />
      </div>
    </el-card>

    <el-drawer
      v-model="drawerVisible"
      title="订单详情"
      size="860px"
      destroy-on-close
      append-to-body
    >
      <template v-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单号">{{ detail.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="服务类型">{{ detail.serviceName }}</el-descriptions-item>
          <el-descriptions-item label="订单状态">
            <el-tag :type="getOrderStatusTagType(detail.orderStatus)">
              {{ formatOrderStatus(detail.orderStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="支付状态">{{ detail.payStatus === 1 ? "已支付" : "未支付" }}</el-descriptions-item>
          <el-descriptions-item label="用户手机号">{{ detail.userPhone }}</el-descriptions-item>
          <el-descriptions-item label="跑腿员手机号">{{ detail.runnerPhone || "-" }}</el-descriptions-item>
          <el-descriptions-item label="实付金额">{{ formatMoney(detail.payAmount) }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatDateTime(detail.createdTime) }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ detail.remark || "-" }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">支付信息</el-divider>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="支付单号">{{ detail.paymentInfo?.payNo || "-" }}</el-descriptions-item>
          <el-descriptions-item label="交易号">{{ detail.paymentInfo?.transactionNo || "-" }}</el-descriptions-item>
          <el-descriptions-item label="支付方式">{{ detail.paymentInfo?.payChannel || "-" }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ formatDateTime(detail.paymentInfo?.payTime) }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">退款信息</el-divider>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="退款单号">{{ detail.refundInfo?.refundNo || "-" }}</el-descriptions-item>
          <el-descriptions-item label="退款金额">{{ formatMoney(detail.refundInfo?.refundAmount) }}</el-descriptions-item>
          <el-descriptions-item label="退款原因">{{ detail.refundInfo?.refundReason || "-" }}</el-descriptions-item>
          <el-descriptions-item label="退款时间">{{ formatDateTime(detail.refundInfo?.refundTime) }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">订单日志</el-divider>
        <el-table :data="detail.logs || []" border>
          <el-table-column prop="fromStatus" label="原状态" min-width="120" />
          <el-table-column prop="toStatus" label="目标状态" min-width="120" />
          <el-table-column prop="operUserName" label="操作人" min-width="120" />
          <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip />
          <el-table-column prop="createdTime" label="时间" min-width="170">
            <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
          </el-table-column>
        </el-table>
      </template>
    </el-drawer>

    <el-dialog v-model="assignDialogVisible" title="人工派单" width="520px">
      <el-form :model="assignForm" label-width="90px">
        <el-form-item label="选择跑腿员">
          <el-select
            v-model="assignForm.runnerId"
            clearable
            filterable
            remote
            :remote-method="handleRunnerSearch"
            :loading="runnerLoading"
            placeholder="请选择跑腿员"
            style="width: 100%"
          >
            <el-option
              v-for="item in runnerOptions"
              :key="item.id"
              :label="`${item.nickname || '跑腿员'} (${item.phone || '-'})${item.runnerNo ? ` - ${item.runnerNo}` : ''}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="派单备注">
          <el-input v-model="assignForm.remark" type="textarea" :rows="4" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAssign">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="cancelDialogVisible" title="取消订单" width="480px">
      <el-form :model="cancelForm" label-width="90px">
        <el-form-item label="取消原因">
          <el-input v-model="cancelForm.cancelReason" type="textarea" :rows="4" placeholder="请输入取消原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCancel">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="exceptionDialogVisible" title="异常标记" width="480px">
      <el-form :model="exceptionForm" label-width="90px">
        <el-form-item label="异常说明">
          <el-input v-model="exceptionForm.remark" type="textarea" :rows="4" placeholder="请输入异常说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="exceptionDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitException">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from "vue";
import { useStore } from "vuex";
import { ElMessage } from "element-plus";
import {
  assignOrder,
  cancelOrder,
  exportOrders,
  getOrderDetail,
  getOrderPage,
  getRunnerPage,
  getSchools,
  markOrderException,
} from "@/api/admin";
import { exportJson, formatDateTime, formatMoney, getPageData } from "@/utils/admin";

const store = useStore();
const profile = computed(() => store.getters["user/profile"]);
const isSuperAdmin = computed(() => !!profile.value?.superAdmin);

const loading = ref(false);
const tableData = ref([]);
const total = ref(0);
const drawerVisible = ref(false);
const detail = ref(null);
const currentOrderId = ref();
const currentOrderCampusId = ref();
const schoolOptions = ref([]);
const runnerOptions = ref([]);
const runnerLoading = ref(false);

const assignDialogVisible = ref(false);
const cancelDialogVisible = ref(false);
const exceptionDialogVisible = ref(false);

const assignForm = reactive({ runnerId: undefined, remark: "" });
const cancelForm = reactive({ cancelReason: "" });
const exceptionForm = reactive({ remark: "" });

const query = reactive({
  orderNo: "",
  userPhone: "",
  runnerPhone: "",
  serviceType: "",
  orderStatus: "",
  payStatus: undefined,
  schoolId: undefined,
  pageNum: 1,
  pageSize: 10,
});

const orderStatusOptions = [
  { label: "待支付", value: "WAIT_PAY" },
  { label: "待接单", value: "WAIT_ACCEPT" },
  { label: "已接单", value: "ACCEPTED" },
  { label: "配送中", value: "IN_PROGRESS" },
  { label: "待确认", value: "WAIT_CONFIRM" },
  { label: "已完成", value: "FINISHED" },
  { label: "已取消", value: "CANCELED" },
  { label: "售后中", value: "AFTER_SALE" },
];

function formatOrderStatus(status) {
  const row = orderStatusOptions.find((item) => item.value === status);
  return row ? row.label : "未知状态";
}

function getOrderStatusTagType(status) {
  const tagTypeMap = {
    WAIT_PAY: "warning",
    WAIT_ACCEPT: "info",
    ACCEPTED: "primary",
    IN_PROGRESS: "primary",
    WAIT_CONFIRM: "warning",
    FINISHED: "success",
    CANCELED: "danger",
    AFTER_SALE: "danger",
  };
  return tagTypeMap[status] || "info";
}

async function loadData() {
  loading.value = true;
  try {
    const response = await getOrderPage(query);
    const page = getPageData(response);
    tableData.value = page.records || [];
    total.value = page.total || 0;
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  query.pageNum = 1;
  loadData();
}

function handleReset() {
  Object.assign(query, {
    orderNo: "",
    userPhone: "",
    runnerPhone: "",
    serviceType: "",
    orderStatus: "",
    payStatus: undefined,
    schoolId: undefined,
    pageNum: 1,
    pageSize: 10,
  });
  loadData();
}

async function showDetail(id) {
  const response = await getOrderDetail(id);
  detail.value = response.data || {};
  drawerVisible.value = true;
}

async function openAssignDialog(row) {
  currentOrderId.value = row.id;
  currentOrderCampusId.value = row.campusId;
  assignForm.runnerId = undefined;
  assignForm.remark = "后台人工派单";
  await loadRunnerOptions("");
  assignDialogVisible.value = true;
}

async function loadRunnerOptions(keyword = "") {
  runnerLoading.value = true;
  try {
    const response = await getRunnerPage({
      keyword: keyword || undefined,
      status: 1,
      schoolId: isSuperAdmin.value ? query.schoolId : undefined,
      campusId: currentOrderCampusId.value,
      pageNum: 1,
      pageSize: 100,
    });
    const page = getPageData(response);
    runnerOptions.value = (page.records || []).map((item) => ({
      id: item.id,
      runnerNo: item.runnerNo,
      nickname: item.nickname,
      phone: item.phone,
    }));
    if (!runnerOptions.value.length) {
      ElMessage.warning("当前校区暂无可派单跑腿员");
    }
  } finally {
    runnerLoading.value = false;
  }
}

function handleRunnerSearch(keyword) {
  loadRunnerOptions(keyword);
}

async function submitAssign() {
  if (!assignForm.runnerId) {
    ElMessage.warning("请先选择跑腿员");
    return;
  }
  await assignOrder(currentOrderId.value, assignForm);
  ElMessage.success("派单成功");
  assignDialogVisible.value = false;
  await loadData();
}

function openCancelDialog(row) {
  currentOrderId.value = row.id;
  cancelForm.cancelReason = "";
  cancelDialogVisible.value = true;
}

async function submitCancel() {
  await cancelOrder(currentOrderId.value, cancelForm);
  ElMessage.success("订单已取消");
  cancelDialogVisible.value = false;
  await loadData();
}

function openExceptionDialog(row) {
  currentOrderId.value = row.id;
  exceptionForm.remark = "";
  exceptionDialogVisible.value = true;
}

async function submitException() {
  await markOrderException(currentOrderId.value, exceptionForm);
  ElMessage.success("已标记异常");
  exceptionDialogVisible.value = false;
  await loadData();
}

async function handleExport() {
  const response = await exportOrders({
    orderStatus: query.orderStatus || undefined,
    payStatus: query.payStatus,
    schoolId: query.schoolId,
  });
  exportJson(`orders-${Date.now()}.json`, response.data || []);
  ElMessage.success("导出成功");
}

async function loadSchools() {
  if (!isSuperAdmin.value) {
    schoolOptions.value = [];
    return;
  }
  const response = await getSchools();
  schoolOptions.value = response.data || [];
}

loadSchools();
loadData();
</script>

<style lang="scss" scoped>
.filter-form {
  margin-bottom: 8px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
