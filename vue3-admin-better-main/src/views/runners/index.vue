<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="申请审核" name="apply">
          <el-form :inline="true" :model="applyQuery" class="filter-form">
            <el-form-item label="关键词">
              <el-input v-model="applyQuery.keyword" clearable placeholder="姓名/手机号/学号" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="applyQuery.status" clearable placeholder="全部状态" style="width: 140px">
                <el-option label="待审核" :value="0" />
                <el-option label="已通过" :value="1" />
                <el-option label="已驳回" :value="2" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="isSuperAdmin" label="学校">
              <el-select v-model="applyQuery.schoolId" clearable placeholder="全部学校" style="width: 180px">
                <el-option
                  v-for="item in schoolOptions"
                  :key="item.id"
                  :label="item.schoolName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="searchApply">查询</el-button>
              <el-button @click="resetApply">重置</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="applyLoading" :data="applyTableData" border>
            <el-table-column prop="schoolName" label="学校" min-width="150" />
            <el-table-column prop="realName" label="姓名" min-width="100" />
            <el-table-column prop="phone" label="手机号" min-width="140" />
            <el-table-column prop="studentNo" label="学号" min-width="120" />
            <el-table-column prop="campusName" label="校区" min-width="120" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="scope">
                <el-tag :type="applyStatusMap[scope.row.status]?.type || 'info'">
                  {{ applyStatusMap[scope.row.status]?.label || scope.row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdTime" label="申请时间" min-width="170">
              <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="220" fixed="right">
              <template #default="scope">
                <el-space>
                  <el-button link type="primary" @click="viewApply(scope.row.id)">详情</el-button>
                  <el-button v-if="scope.row.status === 0" link type="success" @click="approveApply(scope.row)">通过</el-button>
                  <el-button v-if="scope.row.status === 0" link type="danger" @click="openRejectDialog(scope.row)">驳回</el-button>
                </el-space>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="applyQuery.pageNum"
              v-model:page-size="applyQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="applyTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadApplies"
              @size-change="searchApply"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="跑腿员列表" name="runner">
          <el-form :inline="true" :model="runnerQuery" class="filter-form">
            <el-form-item label="关键词">
              <el-input v-model="runnerQuery.keyword" clearable placeholder="编号/昵称/手机号" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="runnerQuery.status" clearable placeholder="全部状态" style="width: 140px">
                <el-option label="正常" :value="1" />
                <el-option label="封禁" :value="0" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="isSuperAdmin" label="学校">
              <el-select v-model="runnerQuery.schoolId" clearable placeholder="全部学校" style="width: 180px">
                <el-option
                  v-for="item in schoolOptions"
                  :key="item.id"
                  :label="item.schoolName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="searchRunner">查询</el-button>
              <el-button @click="resetRunner">重置</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="runnerLoading" :data="runnerTableData" border>
            <el-table-column prop="schoolName" label="学校" min-width="150" />
            <el-table-column prop="campusName" label="校区" min-width="120" />
            <el-table-column prop="runnerNo" label="跑腿员编号" min-width="150" />
            <el-table-column prop="nickname" label="昵称" min-width="120" />
            <el-table-column prop="phone" label="手机号" min-width="140" />
            <el-table-column prop="status" label="账号状态" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
                  {{ scope.row.status === 1 ? "正常" : "封禁" }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="serviceStatus" label="接单状态" width="100">
              <template #default="scope">
                <el-tag :type="scope.row.serviceStatus === 1 ? 'success' : 'info'">
                  {{ scope.row.serviceStatus === 1 ? "可接单" : "暂停" }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="creditScore" label="信用分" width="90" />
            <el-table-column prop="totalIncome" label="累计收入" width="120">
              <template #default="scope">{{ formatMoney(scope.row.totalIncome) }}</template>
            </el-table-column>
            <el-table-column prop="createdTime" label="加入时间" min-width="170">
              <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" fixed="right" width="320">
              <template #default="scope">
                <el-space wrap>
                  <el-button link type="primary" @click="viewRunner(scope.row.id)">详情</el-button>
                  <el-button link type="primary" @click="openEditDialog(scope.row)">编辑</el-button>
                  <el-button link type="warning" @click="toggleRunnerService(scope.row)">
                    {{ scope.row.serviceStatus === 1 ? "暂停接单" : "恢复接单" }}
                  </el-button>
                  <el-button link type="danger" @click="openPunishDialog(scope.row)">处罚</el-button>
                </el-space>
              </template>
            </el-table-column>
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="runnerQuery.pageNum"
              v-model:page-size="runnerQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="runnerTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadRunners"
              @size-change="searchRunner"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-drawer v-model="detailVisible" :title="activeDetailTitle" size="760px">
      <template v-if="activeTab === 'apply' && applyDetail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="姓名">{{ applyDetail.realName }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ applyDetail.phone }}</el-descriptions-item>
          <el-descriptions-item label="学号">{{ applyDetail.studentNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ applyStatusMap[applyDetail.status]?.label }}</el-descriptions-item>
          <el-descriptions-item label="身份证号">{{ applyDetail.idCard }}</el-descriptions-item>
          <el-descriptions-item label="校区">{{ applyDetail.campusName || "-" }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ formatDateTime(applyDetail.createdTime) }}</el-descriptions-item>
          <el-descriptions-item label="审核时间">{{ formatDateTime(applyDetail.auditTime) }}</el-descriptions-item>
        </el-descriptions>
        <el-divider content-position="left">关联用户</el-divider>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="昵称">{{ applyDetail.userInfo?.nickname || '-' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ applyDetail.userInfo?.phone || '-' }}</el-descriptions-item>
        </el-descriptions>
      </template>

      <template v-if="activeTab === 'runner' && runnerDetail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="跑腿员编号">{{ runnerDetail.runnerNo }}</el-descriptions-item>
          <el-descriptions-item label="关联用户">{{ runnerDetail.userInfo?.nickname || '-' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ runnerDetail.userInfo?.phone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="信用分">{{ runnerDetail.creditScore }}</el-descriptions-item>
          <el-descriptions-item label="累计收入">{{ formatMoney(runnerDetail.totalIncome) }}</el-descriptions-item>
          <el-descriptions-item label="好评率">{{ formatPercent(runnerDetail.goodRatingRate) }}</el-descriptions-item>
          <el-descriptions-item label="平均评分">{{ runnerDetail.avgRating }}</el-descriptions-item>
          <el-descriptions-item label="最大处理中单量">{{ runnerDetail.maxProcessingCount }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">账户信息</el-divider>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="可用余额">{{ formatMoney(runnerDetail.accountInfo?.availableBalance) }}</el-descriptions-item>
          <el-descriptions-item label="冻结余额">{{ formatMoney(runnerDetail.accountInfo?.frozenBalance) }}</el-descriptions-item>
          <el-descriptions-item label="累计提现">{{ formatMoney(runnerDetail.accountInfo?.totalWithdraw) }}</el-descriptions-item>
          <el-descriptions-item label="账户状态">{{ runnerDetail.accountInfo?.status ?? '-' }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">提现记录</el-divider>
        <el-table :data="runnerDetail.withdrawRecords || []" border>
          <el-table-column prop="withdrawNo" label="提现单号" min-width="160" />
          <el-table-column prop="amount" label="提现金额" min-width="120">
            <template #default="scope">{{ formatMoney(scope.row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="status" label="状态" min-width="100" />
        </el-table>

        <el-divider content-position="left">处罚记录</el-divider>
        <el-table :data="runnerDetail.punishments || []" border>
          <el-table-column prop="punishType" label="处罚类型" min-width="120" />
          <el-table-column prop="scoreDelta" label="扣分" min-width="80" />
          <el-table-column prop="amount" label="罚款金额" min-width="120">
            <template #default="scope">{{ formatMoney(scope.row.amount) }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip />
        </el-table>
      </template>
    </el-drawer>

    <el-dialog v-model="rejectDialogVisible" title="驳回申请" width="480px">
      <el-form :model="rejectForm" label-width="90px">
        <el-form-item label="驳回原因">
          <el-input v-model="rejectForm.rejectReason" type="textarea" :rows="4" placeholder="请输入驳回原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="punishDialogVisible" title="跑腿员处罚" width="520px">
      <el-form :model="punishForm" label-width="100px">
        <el-form-item label="处罚类型">
          <el-select v-model="punishForm.punishType" style="width: 100%">
            <el-option label="警告" value="警告" />
            <el-option label="扣分" value="扣分" />
            <el-option label="罚款" value="罚款" />
            <el-option label="封禁" value="封禁" />
          </el-select>
        </el-form-item>
        <el-form-item label="扣减信用分">
          <el-input-number v-model="punishForm.scoreDelta" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="罚款金额">
          <el-input-number v-model="punishForm.amount" :min="0" :step="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="处罚说明">
          <el-input v-model="punishForm.remark" type="textarea" :rows="4" placeholder="请输入处罚说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="punishDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitPunish">提交处罚</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="editDialogVisible" title="编辑跑腿员信息" width="560px">
      <el-form :model="editForm" label-width="110px">
        <el-form-item label="学校">
          <el-select
            v-if="isSuperAdmin"
            v-model="editForm.schoolId"
            placeholder="请选择学校"
            style="width: 100%"
            @change="handleEditSchoolChange"
          >
            <el-option
              v-for="item in schoolOptions"
              :key="item.id"
              :label="item.schoolName"
              :value="item.id"
            />
          </el-select>
          <el-input v-else :model-value="editForm.schoolName || '-'" disabled />
        </el-form-item>
        <el-form-item label="校区">
          <el-select v-model="editForm.campusId" placeholder="请选择校区" style="width: 100%">
            <el-option
              v-for="item in filteredEditCampusOptions"
              :key="item.id"
              :label="item.campusName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="跑腿员编号">
          <el-input :model-value="editForm.runnerNo || '-'" disabled />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="editForm.nickname" maxlength="20" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input
            v-model="editForm.phone"
            maxlength="11"
            placeholder="请输入手机号"
            @input="editForm.phone = String(editForm.phone || '').replace(/\D/g, '').slice(0, 11)"
          />
        </el-form-item>
        <el-form-item label="账号状态">
          <el-select v-model="editForm.status" style="width: 100%">
            <el-option label="正常" :value="1" />
            <el-option label="封禁" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="接单状态">
          <el-select v-model="editForm.serviceStatus" style="width: 100%">
            <el-option label="可接单" :value="1" />
            <el-option label="暂停接单" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="信用分">
          <el-input-number v-model="editForm.creditScore" :min="0" :max="100" style="width: 100%" />
        </el-form-item>
        <el-form-item label="最大处理中单量">
          <el-input-number v-model="editForm.maxProcessingCount" :min="1" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from "vue";
import { useStore } from "vuex";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  approveRunnerApply,
  getRunnerApplyDetail,
  getRunnerApplyPage,
  getRunnerCampuses,
  getRunnerDetail,
  getRunnerPage,
  getSchools,
  punishRunner,
  rejectRunnerApply,
  updateRunner,
  updateRunnerServiceStatus,
} from "@/api/admin";
import { formatDateTime, formatMoney, formatPercent, getPageData } from "@/utils/admin";

const store = useStore();
const profile = computed(() => store.getters["user/profile"]);
const isSuperAdmin = computed(() => !!profile.value?.superAdmin);

const activeTab = ref("apply");
const applyLoading = ref(false);
const runnerLoading = ref(false);
const applyTableData = ref([]);
const runnerTableData = ref([]);
const applyTotal = ref(0);
const runnerTotal = ref(0);
const detailVisible = ref(false);
const applyDetail = ref(null);
const runnerDetail = ref(null);
const rejectDialogVisible = ref(false);
const punishDialogVisible = ref(false);
const editDialogVisible = ref(false);
const currentApplyId = ref();
const currentRunnerId = ref();
const schoolOptions = ref([]);
const campusOptions = ref([]);

const applyStatusMap = {
  0: { label: "待审核", type: "warning" },
  1: { label: "已通过", type: "success" },
  2: { label: "已驳回", type: "danger" },
};

const applyQuery = reactive({ keyword: "", status: undefined, schoolId: undefined, pageNum: 1, pageSize: 10 });
const runnerQuery = reactive({ keyword: "", status: undefined, schoolId: undefined, pageNum: 1, pageSize: 10 });
const rejectForm = reactive({ rejectReason: "" });
const punishForm = reactive({ punishType: "警告", scoreDelta: 0, amount: 0, remark: "" });
const editForm = reactive({
  id: undefined,
  schoolId: undefined,
  campusId: undefined,
  schoolName: "",
  campusName: "",
  runnerNo: "",
  nickname: "",
  phone: "",
  status: 1,
  serviceStatus: 1,
  creditScore: 100,
  maxProcessingCount: 3,
});

const activeDetailTitle = computed(() =>
  activeTab.value === "apply" ? "申请详情" : "跑腿员详情"
);
const filteredEditCampusOptions = computed(() => {
  if (isSuperAdmin.value) {
    if (!editForm.schoolId) {
      return campusOptions.value;
    }
    return campusOptions.value.filter((item) => Number(item.schoolId) === Number(editForm.schoolId));
  }
  return campusOptions.value;
});

async function loadApplies() {
  applyLoading.value = true;
  try {
    const response = await getRunnerApplyPage(applyQuery);
    const page = getPageData(response);
    applyTableData.value = page.records;
    applyTotal.value = page.total;
  } finally {
    applyLoading.value = false;
  }
}

async function loadRunners() {
  runnerLoading.value = true;
  try {
    const response = await getRunnerPage(runnerQuery);
    const page = getPageData(response);
    runnerTableData.value = page.records;
    runnerTotal.value = page.total;
  } finally {
    runnerLoading.value = false;
  }
}

function searchApply() {
  applyQuery.pageNum = 1;
  loadApplies();
}

function resetApply() {
  applyQuery.keyword = "";
  applyQuery.status = undefined;
  applyQuery.schoolId = undefined;
  applyQuery.pageNum = 1;
  loadApplies();
}

function searchRunner() {
  runnerQuery.pageNum = 1;
  loadRunners();
}

function resetRunner() {
  runnerQuery.keyword = "";
  runnerQuery.status = undefined;
  runnerQuery.schoolId = undefined;
  runnerQuery.pageNum = 1;
  loadRunners();
}

async function loadSchools() {
  if (!isSuperAdmin.value) {
    schoolOptions.value = [];
    return;
  }
  const response = await getSchools();
  schoolOptions.value = response.data || [];
}

async function loadCampuses() {
  const response = await getRunnerCampuses();
  campusOptions.value = response.data || [];
}

async function viewApply(id) {
  const response = await getRunnerApplyDetail(id);
  applyDetail.value = response.data;
  detailVisible.value = true;
}

async function approveApply(row) {
  await ElMessageBox.confirm(`确认通过 ${row.realName} 的跑腿员申请？`, "审核确认");
  await approveRunnerApply(row.id);
  ElMessage.success("审核通过");
  await Promise.all([loadApplies(), loadRunners()]);
}

function openRejectDialog(row) {
  currentApplyId.value = row.id;
  rejectForm.rejectReason = "";
  rejectDialogVisible.value = true;
}

async function submitReject() {
  await rejectRunnerApply(currentApplyId.value, rejectForm);
  ElMessage.success("已驳回申请");
  rejectDialogVisible.value = false;
  await loadApplies();
}

async function viewRunner(id) {
  const response = await getRunnerDetail(id);
  runnerDetail.value = response.data;
  detailVisible.value = true;
}

async function toggleRunnerService(row) {
  const serviceStatus = row.serviceStatus === 1 ? 0 : 1;
  await updateRunnerServiceStatus(row.id, serviceStatus);
  ElMessage.success("接单状态已更新");
  await loadRunners();
}

async function openEditDialog(row) {
  if (!campusOptions.value.length) {
    await loadCampuses();
  }
  const response = await getRunnerDetail(row.id);
  const data = response.data || {};
  editForm.id = row.id;
  editForm.schoolId = Number(data.schoolId ?? row.schoolId ?? 0) || undefined;
  editForm.campusId = Number(data.campusId ?? row.campusId ?? 0) || undefined;
  editForm.schoolName = data.schoolName || row.schoolName || "";
  editForm.campusName = data.campusName || row.campusName || "";
  editForm.runnerNo = data.runnerNo || row.runnerNo || "";
  editForm.nickname = data.userInfo?.nickname || row.nickname || "";
  editForm.phone = data.userInfo?.phone || row.phone || "";
  editForm.status = Number(data.status ?? row.status ?? 1);
  editForm.serviceStatus = Number(data.serviceStatus ?? row.serviceStatus ?? 1);
  editForm.creditScore = Number(data.creditScore ?? row.creditScore ?? 100);
  editForm.maxProcessingCount = Number(data.maxProcessingCount ?? row.maxProcessingCount ?? 3);
  editDialogVisible.value = true;
}

async function submitEdit() {
  const nickname = (editForm.nickname || "").trim();
  const phone = String(editForm.phone || "").replace(/\D/g, "").slice(0, 11);
  editForm.phone = phone;
  if (!nickname) {
    ElMessage.warning("请输入昵称");
    return;
  }
  if (!/^1\d{10}$/.test(phone)) {
    ElMessage.warning("请输入正确的11位手机号");
    return;
  }
  if (!editForm.campusId) {
    ElMessage.warning("请选择校区");
    return;
  }
  await updateRunner(editForm.id, {
    schoolId: editForm.schoolId,
    campusId: editForm.campusId,
    nickname,
    phone,
    status: editForm.status,
    serviceStatus: editForm.serviceStatus,
    creditScore: editForm.creditScore,
    maxProcessingCount: editForm.maxProcessingCount,
  });
  ElMessage.success("跑腿员信息已更新");
  editDialogVisible.value = false;
  await loadRunners();
  if (detailVisible.value && activeTab.value === "runner" && runnerDetail.value?.id === editForm.id) {
    await viewRunner(editForm.id);
  }
}

function handleEditSchoolChange() {
  if (!editForm.schoolId) {
    return;
  }
  const exists = filteredEditCampusOptions.value.some((item) => Number(item.id) === Number(editForm.campusId));
  if (!exists) {
    editForm.campusId = undefined;
  }
}

function openPunishDialog(row) {
  currentRunnerId.value = row.id;
  punishForm.punishType = "警告";
  punishForm.scoreDelta = 0;
  punishForm.amount = 0;
  punishForm.remark = "";
  punishDialogVisible.value = true;
}

async function submitPunish() {
  await punishRunner(currentRunnerId.value, punishForm);
  ElMessage.success("处罚成功");
  punishDialogVisible.value = false;
  await loadRunners();
}

loadSchools();
loadCampuses();
loadApplies();
loadRunners();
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
