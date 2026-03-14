<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" clearable placeholder="用户编号/昵称/手机号" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 140px">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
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
          </el-space>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="tableData" border>
        <el-table-column prop="userNo" label="用户编号" min-width="140" />
        <el-table-column prop="nickname" label="昵称" min-width="120" />
        <el-table-column prop="phone" label="手机号" min-width="140" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
              {{ scope.row.status === 1 ? "正常" : "禁用" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="orderCount" label="订单数" width="90" />
        <el-table-column label="黑名单" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.isBlacklisted ? 'danger' : 'info'">
              {{ scope.row.isBlacklisted ? "是" : "否" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdTime" label="注册时间" min-width="170">
          <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="250">
          <template #default="scope">
            <el-space wrap>
              <el-button link type="primary" @click="showDetail(scope.row.id)">详情</el-button>
              <el-button link type="warning" @click="toggleStatus(scope.row)">
                {{ scope.row.status === 1 ? "禁用" : "启用" }}
              </el-button>
              <el-button link type="danger" @click="toggleBlacklist(scope.row)">
                {{ scope.row.isBlacklisted ? "移出黑名单" : "加入黑名单" }}
              </el-button>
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

    <el-drawer v-model="drawerVisible" title="用户详情" size="760px">
      <template v-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户编号">{{ detail.userNo }}</el-descriptions-item>
          <el-descriptions-item label="昵称">{{ detail.nickname }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detail.phone }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ detail.status === 1 ? "正常" : "禁用" }}</el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ formatDateTime(detail.createdTime) }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ formatDateTime(detail.updatedTime) }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">实名信息</el-divider>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="姓名">{{ detail.realnameInfo?.realName || "-" }}</el-descriptions-item>
          <el-descriptions-item label="认证状态">{{ detail.realnameInfo?.authStatus ?? "-" }}</el-descriptions-item>
          <el-descriptions-item label="身份证号">{{ detail.realnameInfo?.idCard || "-" }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ formatDateTime(detail.realnameInfo?.createdTime) }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">地址列表</el-divider>
        <el-table :data="detail.addresses || []" border>
          <el-table-column prop="contactName" label="联系人" min-width="100" />
          <el-table-column prop="contactPhone" label="联系电话" min-width="140" />
          <el-table-column prop="addressDetail" label="详细地址" min-width="240" />
          <el-table-column prop="tagName" label="标签" min-width="100" />
        </el-table>

        <el-divider content-position="left">订单记录</el-divider>
        <el-table :data="detail.orders || []" border>
          <el-table-column prop="orderNo" label="订单号" min-width="160" />
          <el-table-column prop="serviceName" label="服务类型" min-width="120" />
          <el-table-column prop="orderStatus" label="订单状态" min-width="120" />
          <el-table-column prop="payAmount" label="金额" min-width="100">
            <template #default="scope">{{ formatMoney(scope.row.payAmount) }}</template>
          </el-table-column>
        </el-table>

        <el-divider content-position="left">投诉记录</el-divider>
        <el-table :data="detail.complaints || []" border>
          <el-table-column prop="complaintNo" label="投诉单号" min-width="160" />
          <el-table-column prop="complaintType" label="投诉类型" min-width="120" />
          <el-table-column prop="status" label="状态" min-width="100" />
          <el-table-column prop="complaintContent" label="内容" min-width="220" show-overflow-tooltip />
        </el-table>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from "vue";
import { useStore } from "vuex";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  getSchools,
  getUserDetail,
  getUserPage,
  updateUserBlacklist,
  updateUserStatus,
} from "@/api/admin";
import { formatDateTime, formatMoney, getPageData } from "@/utils/admin";

const store = useStore();
const profile = computed(() => store.getters["user/profile"]);
const isSuperAdmin = computed(() => !!profile.value?.superAdmin);

const loading = ref(false);
const drawerVisible = ref(false);
const detail = ref(null);
const tableData = ref([]);
const total = ref(0);
const schoolOptions = ref([]);

const query = reactive({
  keyword: "",
  status: undefined,
  schoolId: undefined,
  pageNum: 1,
  pageSize: 10,
});

async function loadData() {
  loading.value = true;
  try {
    const response = await getUserPage(query);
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
  query.schoolId = undefined;
  query.pageNum = 1;
  loadData();
}

async function loadSchools() {
  if (!isSuperAdmin.value) {
    schoolOptions.value = [];
    return;
  }
  const response = await getSchools();
  schoolOptions.value = response.data || [];
}

async function showDetail(id) {
  const response = await getUserDetail(id);
  detail.value = response.data;
  drawerVisible.value = true;
}

async function toggleStatus(row) {
  const targetStatus = row.status === 1 ? 0 : 1;
  await ElMessageBox.confirm(`确认${targetStatus === 1 ? "启用" : "禁用"}该用户？`, "操作确认");
  await updateUserStatus(row.id, targetStatus);
  ElMessage.success("操作成功");
  await loadData();
}

async function toggleBlacklist(row) {
  const blacklisted = row.isBlacklisted ? 0 : 1;
  await ElMessageBox.confirm(
    `确认${blacklisted ? "加入" : "移出"}黑名单？`,
    "操作确认"
  );
  await updateUserBlacklist(row.id, blacklisted);
  ElMessage.success("操作成功");
  await loadData();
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
