<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="支付记录" name="payments">
          <div class="toolbar-row">
            <el-input
              v-model="paymentQuery.keyword"
              clearable
              placeholder="订单号/支付单号/交易号"
              style="width: 320px"
            />
            <el-select v-model="paymentQuery.status" clearable placeholder="支付状态" style="width: 140px">
              <el-option label="未支付" :value="0" />
              <el-option label="已支付" :value="1" />
            </el-select>
            <el-select
              v-if="isSuperAdmin"
              v-model="paymentQuery.schoolId"
              clearable
              filterable
              placeholder="全部学校"
              style="width: 180px"
            >
              <el-option
                v-for="item in schoolOptions"
                :key="item.id"
                :label="item.schoolName"
                :value="item.id"
              />
            </el-select>
            <el-button type="primary" @click="searchPayments">查询</el-button>
          </div>
          <el-table v-loading="paymentsLoading" :data="payments" border>
            <el-table-column prop="payNo" label="支付单号" min-width="160" />
            <el-table-column prop="orderNo" label="订单号" min-width="160" />
            <el-table-column prop="payAmount" label="支付金额" min-width="120">
              <template #default="scope">{{ formatMoney(scope.row.payAmount) }}</template>
            </el-table-column>
            <el-table-column prop="payStatus" label="状态" min-width="100" />
            <el-table-column prop="payChannel" label="支付渠道" min-width="120" />
            <el-table-column prop="createdTime" label="创建时间" min-width="170">
              <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="scope">
                <el-button link type="danger" @click="openRefundDialog(scope.row)">发起退款</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination
              v-model:current-page="paymentQuery.pageNum"
              v-model:page-size="paymentQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="paymentTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadPayments"
              @size-change="searchPayments"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="退款记录" name="refunds">
          <div class="toolbar-row">
            <el-input
              v-model="refundQuery.keyword"
              clearable
              placeholder="退款单号/退款原因"
              style="width: 320px"
            />
            <el-select v-model="refundQuery.status" clearable placeholder="退款状态" style="width: 140px">
              <el-option label="待处理" :value="0" />
              <el-option label="已退款" :value="1" />
            </el-select>
            <el-select
              v-if="isSuperAdmin"
              v-model="refundQuery.schoolId"
              clearable
              filterable
              placeholder="全部学校"
              style="width: 180px"
            >
              <el-option
                v-for="item in schoolOptions"
                :key="item.id"
                :label="item.schoolName"
                :value="item.id"
              />
            </el-select>
            <el-button type="primary" @click="searchRefunds">查询</el-button>
          </div>
          <el-table v-loading="refundsLoading" :data="refunds" border>
            <el-table-column prop="refundNo" label="退款单号" min-width="160" />
            <el-table-column prop="refundAmount" label="退款金额" min-width="120">
              <template #default="scope">{{ formatMoney(scope.row.refundAmount) }}</template>
            </el-table-column>
            <el-table-column prop="refundReason" label="退款原因" min-width="220" show-overflow-tooltip />
            <el-table-column prop="refundStatus" label="状态" min-width="100" />
            <el-table-column prop="refundTime" label="退款时间" min-width="170">
              <template #default="scope">{{ formatDateTime(scope.row.refundTime) }}</template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination
              v-model:current-page="refundQuery.pageNum"
              v-model:page-size="refundQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="refundTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadRefunds"
              @size-change="searchRefunds"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="收益结算" name="incomes">
          <div class="toolbar-row">
            <el-input
              v-model="incomeQuery.keyword"
              clearable
              placeholder="跑腿员编号/收益类型"
              style="width: 320px"
            />
            <el-select
              v-if="isSuperAdmin"
              v-model="incomeQuery.schoolId"
              clearable
              filterable
              placeholder="全部学校"
              style="width: 180px"
            >
              <el-option
                v-for="item in schoolOptions"
                :key="item.id"
                :label="item.schoolName"
                :value="item.id"
              />
            </el-select>
            <el-button type="primary" @click="searchIncomes">查询</el-button>
          </div>
          <el-table v-loading="incomeLoading" :data="incomes" border>
            <el-table-column prop="runnerNo" label="跑腿员编号" min-width="150" />
            <el-table-column prop="incomeType" label="收益类型" min-width="120" />
            <el-table-column prop="incomeAmount" label="收益金额" min-width="120">
              <template #default="scope">{{ formatMoney(scope.row.incomeAmount) }}</template>
            </el-table-column>
            <el-table-column prop="createdTime" label="入账时间" min-width="170">
              <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination
              v-model:current-page="incomeQuery.pageNum"
              v-model:page-size="incomeQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="incomeTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadIncomes"
              @size-change="searchIncomes"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="提现审核" name="withdraws">
          <div class="toolbar-row">
            <el-input
              v-model="withdrawQuery.keyword"
              clearable
              placeholder="提现单号/跑腿员编号"
              style="width: 320px"
            />
            <el-select v-model="withdrawQuery.status" clearable placeholder="提现状态" style="width: 140px">
              <el-option label="待审核" :value="0" />
              <el-option label="审核中" :value="1" />
              <el-option label="已驳回" :value="2" />
              <el-option label="已打款" :value="3" />
            </el-select>
            <el-select
              v-if="isSuperAdmin"
              v-model="withdrawQuery.schoolId"
              clearable
              filterable
              placeholder="全部学校"
              style="width: 180px"
            >
              <el-option
                v-for="item in schoolOptions"
                :key="item.id"
                :label="item.schoolName"
                :value="item.id"
              />
            </el-select>
            <el-button type="primary" @click="searchWithdraws">查询</el-button>
          </div>
          <el-table v-loading="withdrawLoading" :data="withdraws" border>
            <el-table-column prop="withdrawNo" label="提现单号" min-width="160" />
            <el-table-column prop="runnerNo" label="跑腿员编号" min-width="150" />
            <el-table-column prop="amount" label="提现金额" min-width="120">
              <template #default="scope">{{ formatMoney(scope.row.amount) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" min-width="100" />
            <el-table-column prop="createdTime" label="申请时间" min-width="170">
              <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="scope">
                <el-space>
                  <el-button link type="success" @click="approve(scope.row)">通过</el-button>
                  <el-button link type="danger" @click="openRejectDialog(scope.row)">驳回</el-button>
                </el-space>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination
              v-model:current-page="withdrawQuery.pageNum"
              v-model:page-size="withdrawQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="withdrawTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadWithdraws"
              @size-change="searchWithdraws"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="refundDialogVisible" title="发起退款" width="520px">
      <el-form :model="refundForm" label-width="100px">
        <el-form-item label="支付记录ID">
          <el-input v-model="refundForm.paymentId" disabled />
        </el-form-item>
        <el-form-item label="退款金额">
          <el-input-number v-model="refundForm.refundAmount" :min="0" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="退款原因">
          <el-input v-model="refundForm.refundReason" type="textarea" :rows="4" placeholder="请输入退款原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRefund">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="rejectDialogVisible" title="驳回提现" width="520px">
      <el-form :model="rejectForm" label-width="100px">
        <el-form-item label="驳回原因">
          <el-input v-model="rejectForm.rejectReason" type="textarea" :rows="4" placeholder="请输入驳回原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReject">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from "vue";
import { useStore } from "vuex";
import { ElMessage } from "element-plus";
import {
  applyRefund,
  approveWithdraw,
  getPaymentPage,
  getRefundPage,
  getRunnerIncomePage,
  getSchools,
  getWithdrawPage,
  rejectWithdraw,
} from "@/api/admin";
import { formatDateTime, formatMoney, getPageData } from "@/utils/admin";

const store = useStore();
const profile = computed(() => store.getters["user/profile"]);
const isSuperAdmin = computed(() => !!profile.value?.superAdmin);

const activeTab = ref("payments");
const paymentsLoading = ref(false);
const refundsLoading = ref(false);
const incomeLoading = ref(false);
const withdrawLoading = ref(false);

const payments = ref([]);
const refunds = ref([]);
const incomes = ref([]);
const withdraws = ref([]);
const schoolOptions = ref([]);

const paymentTotal = ref(0);
const refundTotal = ref(0);
const incomeTotal = ref(0);
const withdrawTotal = ref(0);

const refundDialogVisible = ref(false);
const rejectDialogVisible = ref(false);
const currentWithdrawId = ref();

const paymentQuery = reactive({ keyword: "", status: undefined, schoolId: undefined, pageNum: 1, pageSize: 10 });
const refundQuery = reactive({ keyword: "", status: undefined, schoolId: undefined, pageNum: 1, pageSize: 10 });
const incomeQuery = reactive({ keyword: "", schoolId: undefined, pageNum: 1, pageSize: 10 });
const withdrawQuery = reactive({ keyword: "", status: undefined, schoolId: undefined, pageNum: 1, pageSize: 10 });
const refundForm = reactive({ paymentId: "", refundAmount: 0, refundReason: "" });
const rejectForm = reactive({ rejectReason: "" });

async function loadSchools() {
  if (!isSuperAdmin.value) {
    schoolOptions.value = [];
    return;
  }
  const response = await getSchools();
  schoolOptions.value = response.data || [];
}

async function loadPayments() {
  paymentsLoading.value = true;
  try {
    const response = await getPaymentPage(paymentQuery);
    const page = getPageData(response);
    payments.value = page.records;
    paymentTotal.value = page.total;
  } finally {
    paymentsLoading.value = false;
  }
}

async function loadRefunds() {
  refundsLoading.value = true;
  try {
    const response = await getRefundPage(refundQuery);
    const page = getPageData(response);
    refunds.value = page.records;
    refundTotal.value = page.total;
  } finally {
    refundsLoading.value = false;
  }
}

async function loadIncomes() {
  incomeLoading.value = true;
  try {
    const response = await getRunnerIncomePage(incomeQuery);
    const page = getPageData(response);
    incomes.value = page.records;
    incomeTotal.value = page.total;
  } finally {
    incomeLoading.value = false;
  }
}

async function loadWithdraws() {
  withdrawLoading.value = true;
  try {
    const response = await getWithdrawPage(withdrawQuery);
    const page = getPageData(response);
    withdraws.value = page.records;
    withdrawTotal.value = page.total;
  } finally {
    withdrawLoading.value = false;
  }
}

const searchPayments = () => {
  paymentQuery.pageNum = 1;
  loadPayments();
};
const searchRefunds = () => {
  refundQuery.pageNum = 1;
  loadRefunds();
};
const searchIncomes = () => {
  incomeQuery.pageNum = 1;
  loadIncomes();
};
const searchWithdraws = () => {
  withdrawQuery.pageNum = 1;
  loadWithdraws();
};

function openRefundDialog(row) {
  refundForm.paymentId = row.id;
  refundForm.refundAmount = row.payAmount || 0;
  refundForm.refundReason = "售后退款";
  refundDialogVisible.value = true;
}

async function submitRefund() {
  await applyRefund(refundForm);
  ElMessage.success("退款申请已提交");
  refundDialogVisible.value = false;
  await Promise.all([loadPayments(), loadRefunds()]);
}

async function approve(row) {
  await approveWithdraw(row.id);
  ElMessage.success("已审核通过");
  await loadWithdraws();
}

function openRejectDialog(row) {
  currentWithdrawId.value = row.id;
  rejectForm.rejectReason = "";
  rejectDialogVisible.value = true;
}

async function submitReject() {
  await rejectWithdraw(currentWithdrawId.value, rejectForm);
  ElMessage.success("已驳回提现申请");
  rejectDialogVisible.value = false;
  await loadWithdraws();
}

loadSchools();
loadPayments();
loadRefunds();
loadIncomes();
loadWithdraws();
</script>

<style lang="scss" scoped>
.toolbar-row {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
