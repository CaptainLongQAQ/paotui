<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" clearable placeholder="投诉单号/类型/内容" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 140px">
            <el-option label="待处理" :value="0" />
            <el-option label="处理中" :value="1" />
            <el-option label="已完成" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="tableData" border>
        <el-table-column prop="complaintNo" label="投诉单号" min-width="170" />
        <el-table-column prop="complaintType" label="投诉类型" min-width="120" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="statusMap[scope.row.status]?.type || 'info'">
              {{ statusMap[scope.row.status]?.label || scope.row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="complaintContent" label="投诉内容" min-width="260" show-overflow-tooltip />
        <el-table-column prop="createdTime" label="提交时间" min-width="170">
          <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="180">
          <template #default="scope">
            <el-space>
              <el-button link type="primary" @click="showDetail(scope.row.id)">详情</el-button>
              <el-button link type="success" @click="openHandleDialog(scope.row)">处理</el-button>
              <el-button link type="warning" @click="openLogDialog(scope.row)">跟进记录</el-button>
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

    <el-drawer v-model="drawerVisible" title="投诉详情" size="820px">
      <template v-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="投诉单号">{{ detail.complaintNo }}</el-descriptions-item>
          <el-descriptions-item label="投诉类型">{{ detail.complaintType }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusMap[detail.status]?.label }}</el-descriptions-item>
          <el-descriptions-item label="责任归属">{{ detail.responsibilityType || '-' }}</el-descriptions-item>
          <el-descriptions-item label="投诉内容" :span="2">{{ detail.complaintContent }}</el-descriptions-item>
          <el-descriptions-item label="处理结果" :span="2">{{ detail.resultDesc || '-' }}</el-descriptions-item>
          <el-descriptions-item label="补偿金额">{{ formatMoney(detail.compensationAmount) }}</el-descriptions-item>
          <el-descriptions-item label="退款金额">{{ formatMoney(detail.refundAmount) }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">关联订单</el-divider>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单号">{{ detail.orderInfo?.orderNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="服务类型">{{ detail.orderInfo?.serviceName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="用户手机号">{{ detail.orderInfo?.userPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="跑腿员手机号">{{ detail.orderInfo?.runnerPhone || '-' }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">处理日志</el-divider>
        <el-table :data="detail.logs || []" border>
          <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
          <el-table-column prop="operRole" label="角色" min-width="100" />
          <el-table-column prop="createdTime" label="时间" min-width="170">
            <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
          </el-table-column>
        </el-table>
      </template>
    </el-drawer>

    <el-dialog v-model="handleDialogVisible" title="处理投诉" width="560px">
      <el-form :model="handleForm" label-width="110px">
        <el-form-item label="处理状态">
          <el-select v-model="handleForm.status" style="width: 100%">
            <el-option label="处理中" :value="1" />
            <el-option label="已完成" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="责任归属">
          <el-input v-model="handleForm.responsibilityType" placeholder="如 用户 / 跑腿员 / 平台" />
        </el-form-item>
        <el-form-item label="补偿金额">
          <el-input-number v-model="handleForm.compensationAmount" :min="0" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="退款金额">
          <el-input-number v-model="handleForm.refundAmount" :min="0" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="处理结果">
          <el-input v-model="handleForm.resultDesc" type="textarea" :rows="4" placeholder="请输入处理结果" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitHandle">确认处理</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="logDialogVisible" title="新增跟进记录" width="520px">
      <el-form :model="logForm" label-width="90px">
        <el-form-item label="跟进内容">
          <el-input v-model="logForm.content" type="textarea" :rows="4" placeholder="请输入跟进内容" />
        </el-form-item>
        <el-form-item label="附件地址">
          <el-input v-model="logForm.attachment" placeholder="可选，填写附件地址" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="logDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitLog">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import {
  addComplaintLog,
  getComplaintDetail,
  getComplaintPage,
  handleComplaint,
} from "@/api/admin";
import { formatDateTime, formatMoney, getPageData } from "@/utils/admin";

const statusMap = {
  0: { label: "待处理", type: "warning" },
  1: { label: "处理中", type: "primary" },
  2: { label: "已完成", type: "success" },
};

const loading = ref(false);
const tableData = ref([]);
const total = ref(0);
const drawerVisible = ref(false);
const handleDialogVisible = ref(false);
const logDialogVisible = ref(false);
const detail = ref(null);
const currentId = ref();

const query = reactive({ keyword: "", status: undefined, pageNum: 1, pageSize: 10 });
const handleForm = reactive({
  status: 2,
  responsibilityType: "平台",
  resultDesc: "",
  compensationAmount: 0,
  refundAmount: 0,
});
const logForm = reactive({ content: "", attachment: "" });

async function loadData() {
  loading.value = true;
  try {
    const response = await getComplaintPage(query);
    const page = getPageData(response);
    tableData.value = page.records;
    total.value = page.total;
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  query.pageNum = 1;
  loadData();
}

function handleReset() {
  query.keyword = "";
  query.status = undefined;
  query.pageNum = 1;
  loadData();
}

async function showDetail(id) {
  const response = await getComplaintDetail(id);
  detail.value = response.data;
  drawerVisible.value = true;
}

function openHandleDialog(row) {
  currentId.value = row.id;
  handleForm.status = 2;
  handleForm.responsibilityType = "平台";
  handleForm.resultDesc = "";
  handleForm.compensationAmount = 0;
  handleForm.refundAmount = 0;
  handleDialogVisible.value = true;
}

async function submitHandle() {
  await handleComplaint(currentId.value, handleForm);
  ElMessage.success("处理成功");
  handleDialogVisible.value = false;
  await loadData();
}

function openLogDialog(row) {
  currentId.value = row.id;
  logForm.content = "";
  logForm.attachment = "";
  logDialogVisible.value = true;
}

async function submitLog() {
  await addComplaintLog(currentId.value, logForm);
  ElMessage.success("跟进记录已保存");
  logDialogVisible.value = false;
  if (drawerVisible.value && detail.value?.id === currentId.value) {
    await showDetail(currentId.value);
  }
  await loadData();
}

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
