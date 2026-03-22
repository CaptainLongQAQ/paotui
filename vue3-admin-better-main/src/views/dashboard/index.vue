<template>
  <div v-loading="loading" class="rayin-dashboard">
    <div class="page-intro">
      <h2 class="page-title">仪表盘</h2>
      <p class="page-subtitle">欢迎回来！这是后台账户概览。</p>
    </div>

    <el-row :gutter="16" class="metrics-row">
      <el-col
        v-for="card in metricCards"
        :key="card.label"
        :xl="6"
        :lg="12"
        :md="12"
        :sm="12"
        :xs="24"
      >
        <el-card class="metric-card" shadow="never">
          <div class="metric-content">
            <div :class="['metric-icon', `metric-icon--${card.tone}`]">
              <el-icon><component :is="card.icon" /></el-icon>
            </div>
            <div class="metric-main">
              <div class="metric-label">{{ card.label }}</div>
              <div class="metric-value">{{ card.value }}</div>
              <div class="metric-desc">{{ card.desc }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="filter-card" shadow="never">
      <div class="filter-bar">
        <div class="filter-left">
          <span class="filter-label">时间范围:</span>
          <el-select
            v-model="filters.range"
            class="filter-control"
            size="default"
            @change="refreshView"
          >
            <el-option label="近 7 天" value="7d" />
            <el-option label="近 15 天" value="15d" />
            <el-option label="近 30 天" value="30d" />
          </el-select>
        </div>
        <div class="filter-right">
          <span class="filter-label">粒度:</span>
          <el-select
            v-model="filters.granularity"
            class="filter-control"
            size="default"
            @change="refreshView"
          >
            <el-option label="按天" value="day" />
            <el-option label="按周" value="week" />
          </el-select>
        </div>
        <div v-if="isSuperAdmin" class="filter-right">
          <span class="filter-label">学校:</span>
          <el-select
            v-model="filters.schoolId"
            clearable
            class="filter-control"
            size="default"
            placeholder="全部学校"
            @change="refreshView"
          >
            <el-option
              v-for="item in schoolOptions"
              :key="item.id"
              :label="item.schoolName"
              :value="item.id"
            />
          </el-select>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16" class="charts-row">
      <el-col :xl="12" :lg="12" :md="24" :sm="24" :xs="24">
        <el-card class="panel-card" shadow="never">
          <template #header>
            <div class="panel-header">服务类型分布</div>
          </template>
          <div class="distribution-wrap">
            <div ref="distributionRef" class="distribution-chart"></div>
            <el-table
              :data="distributionTable"
              class="distribution-table"
              size="small"
              border
            >
              <el-table-column prop="name" label="类型" min-width="120" />
              <el-table-column prop="count" label="订单量" min-width="90" />
              <el-table-column prop="percent" label="占比" min-width="80" />
            </el-table>
          </div>
        </el-card>
      </el-col>
      <el-col :xl="12" :lg="12" :md="24" :sm="24" :xs="24">
        <el-card class="panel-card" shadow="never">
          <template #header>
            <div class="panel-header">订单与收入趋势</div>
          </template>
          <div ref="trendRef" class="trend-chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="bottom-row">
      <el-col :xl="16" :lg="16" :md="24" :sm="24" :xs="24">
        <el-card class="panel-card" shadow="never">
          <template #header>
            <div class="panel-header with-right">
              <span>最近动态</span>
              <el-tag type="info" effect="plain">{{ rangeLabel }}</el-tag>
            </div>
          </template>
          <div class="activity-list">
            <div
              v-for="item in recentActivities"
              :key="item.id"
              class="activity-item"
            >
              <div class="activity-left">
                <div class="activity-icon">
                  <el-icon><Ticket /></el-icon>
                </div>
                <div>
                  <div class="activity-title">{{ item.title }}</div>
                  <div class="activity-time">{{ item.time }}</div>
                </div>
              </div>
              <div class="activity-right">
                <div class="activity-amount">{{ item.amount }}</div>
                <div class="activity-meta">{{ item.meta }}</div>
              </div>
            </div>
            <el-empty
              v-if="!recentActivities.length"
              description="暂无动态数据"
              :image-size="80"
            />
          </div>
        </el-card>
      </el-col>
      <el-col :xl="8" :lg="8" :md="24" :sm="24" :xs="24">
        <el-card class="panel-card" shadow="never">
          <template #header>
            <div class="panel-header">快捷操作</div>
          </template>
          <div class="quick-actions">
            <div
              v-for="action in quickActions"
              :key="action.label"
              class="quick-action"
              @click="go(action.path)"
            >
              <div :class="['quick-icon', `quick-icon--${action.tone}`]">
                <el-icon><component :is="action.icon" /></el-icon>
              </div>
              <div class="quick-text">
                <div class="quick-title">{{ action.label }}</div>
                <div class="quick-desc">{{ action.desc }}</div>
              </div>
              <el-icon class="quick-arrow"><ArrowRight /></el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import * as echarts from "echarts";
import {
  ArrowRight,
  Bell,
  Coin,
  DataLine,
  Histogram,
  Odometer,
  PieChart,
  Ticket,
  Tickets,
  UserFilled,
  WalletFilled,
} from "@element-plus/icons-vue";
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useRouter } from "vue-router";
import { useStore } from "vuex";
import {
  getDashboardOverview,
  getOrderTrend,
  getRevenueTrend,
  getSchools,
  getServiceDistribution,
} from "@/api/admin";
import { formatMoney } from "@/utils/admin";

const router = useRouter();
const store = useStore();
const profile = computed(() => store.getters["user/profile"]);
const isSuperAdmin = computed(() => !!profile.value?.superAdmin);

const loading = ref(false);
const filters = ref({
  range: "7d",
  granularity: "day",
  schoolId: undefined,
});
const schoolOptions = ref([]);

const overview = ref({});
const orderTrend = ref([]);
const revenueTrend = ref([]);
const serviceDistribution = ref([]);

const distributionRef = ref();
const trendRef = ref();

let distributionChart;
let trendChart;

const rangeLabel = computed(() =>
  filters.value.range === "15d"
    ? "近 15 天"
    : filters.value.range === "30d"
      ? "近 30 天"
      : "近 7 天"
);

const rangeMetricLabel = computed(() =>
  filters.value.range === "15d"
    ? "近15天"
    : filters.value.range === "30d"
      ? "近30天"
      : "近7天"
);

function getTrendValue(item) {
  return Number(item?.value ?? item?.count ?? item?.amount ?? 0);
}

const orderTotal = computed(() =>
  orderTrend.value.reduce((sum, item) => sum + getTrendValue(item), 0)
);

const revenueTotal = computed(() =>
  revenueTrend.value.reduce((sum, item) => sum + getTrendValue(item), 0)
);

const metricCards = computed(() => [
  {
    label: "今日订单",
    value: formatNumber(overview.value.todayOrderCount),
    desc: "今日新增有效订单",
    icon: Ticket,
    tone: "mint",
  },
  {
    label: "今日营收",
    value: formatMoney(overview.value.todayRevenue),
    desc: "今日已支付订单收入",
    icon: WalletFilled,
    tone: "purple",
  },
  {
    label: "活跃跑腿员",
    value: formatNumber(overview.value.activeRunnerCount),
    desc: "当前可接单跑腿员",
    icon: UserFilled,
    tone: "blue",
  },
  {
    label: "总营收额",
    value: formatMoney(overview.value.totalRevenue),
    desc: "累计已支付订单营收",
    icon: Bell,
    tone: "orange",
  },
  {
    label: "待处理投诉",
    value: formatNumber(overview.value.waitingComplaintCount),
    desc: "售后待跟进",
    icon: Tickets,
    tone: "red",
  },
  {
    label: "平台用户",
    value: formatNumber(overview.value.totalUserCount),
    desc: "累计注册用户规模",
    icon: Odometer,
    tone: "cyan",
  },
  {
    label: `${rangeMetricLabel.value}订单`,
    value: formatNumber(orderTotal.value),
    desc: "最近周期订单总量",
    icon: Histogram,
    tone: "teal",
  },
  {
    label: `${rangeMetricLabel.value}营收`,
    value: formatMoney(revenueTotal.value),
    desc: "最近周期累计营收",
    icon: Coin,
    tone: "emerald",
  },
]);

const distributionTable = computed(() => {
  const total = serviceDistribution.value.reduce(
    (sum, item) => sum + Number(item.count || 0),
    0
  );
  return serviceDistribution.value.map((item) => ({
    name: item.serviceName || "其他服务",
    count: Number(item.count || 0),
    percent: total ? `${((Number(item.count || 0) / total) * 100).toFixed(1)}%` : "0.0%",
  }));
});

const recentActivities = computed(() => {
  if (!orderTrend.value.length && !revenueTrend.value.length) return [];
  const rows = (orderTrend.value || []).slice(-5).reverse();
  return rows.map((item, index) => {
    const sameDayRevenue = revenueTrend.value.find((row) => row.date === item.date);
    const amount = getTrendValue(sameDayRevenue);
    return {
      id: `${item.date}-${index}`,
      title: `${item.date} 订单动态`,
      time: `统计日期：${item.date}`,
      amount: formatMoney(amount),
      meta: `${formatNumber(getTrendValue(item))} 单`,
    };
  });
});

const quickActions = [
  {
    label: "订单管理",
    desc: "查看订单列表并处理异常订单",
    icon: Tickets,
    path: "/orders",
    tone: "mint",
  },
  {
    label: "跑腿员管理",
    desc: "审核申请并管理服务状态",
    icon: UserFilled,
    path: "/runners",
    tone: "blue",
  },
  {
    label: "营销运营",
    desc: "管理优惠券并查看发放情况",
    icon: PieChart,
    path: "/coupons",
    tone: "purple",
  },
  {
    label: "财务结算",
    desc: "查看提现与结算流水明细",
    icon: DataLine,
    path: "/finance",
    tone: "orange",
  },
];

function formatNumber(value) {
  const number = Number(value || 0);
  return Number.isFinite(number) ? number.toLocaleString("zh-CN") : "0";
}

function setFallbackData() {
  if (!orderTrend.value.length) {
    orderTrend.value = [
      { date: "03-05", value: 35 },
      { date: "03-06", value: 42 },
      { date: "03-07", value: 38 },
      { date: "03-08", value: 46 },
      { date: "03-09", value: 51 },
      { date: "03-10", value: 48 },
      { date: "03-11", value: 44 },
    ];
  }
  if (!revenueTrend.value.length) {
    revenueTrend.value = [
      { date: "03-05", value: 132.5 },
      { date: "03-06", value: 168.2 },
      { date: "03-07", value: 154.8 },
      { date: "03-08", value: 189.7 },
      { date: "03-09", value: 205.1 },
      { date: "03-10", value: 196.6 },
      { date: "03-11", value: 182.4 },
    ];
  }
  if (!serviceDistribution.value.length) {
    serviceDistribution.value = [
      { serviceName: "快递代取", count: 108 },
      { serviceName: "外卖代拿", count: 86 },
      { serviceName: "文件送达", count: 53 },
      { serviceName: "其他服务", count: 31 },
    ];
  }
}

async function loadData() {
  loading.value = true;
  try {
    const params = {
      schoolId: filters.value.schoolId || undefined,
    };
    const [overviewRes, orderRes, revenueRes, distributionRes] = await Promise.all([
      getDashboardOverview(params),
      getOrderTrend(params),
      getRevenueTrend(params),
      getServiceDistribution(params),
    ]);
    overview.value = overviewRes?.data || {};
    orderTrend.value = orderRes?.data || [];
    revenueTrend.value = revenueRes?.data || [];
    serviceDistribution.value = distributionRes?.data || [];
  } catch (error) {
    console.error("仪表盘数据加载失败:", error);
  } finally {
    setFallbackData();
    await nextTick();
    initCharts();
    updateCharts();
    loading.value = false;
  }
}

function initCharts() {
  if (distributionRef.value && !distributionChart) {
    distributionChart = echarts.init(distributionRef.value);
  }
  if (trendRef.value && !trendChart) {
    trendChart = echarts.init(trendRef.value);
  }
}

function updateCharts() {
  if (distributionChart) {
    distributionChart.setOption({
      tooltip: { trigger: "item" },
      color: ["#22c55e", "#14b8a6", "#60a5fa", "#a78bfa", "#f59e0b"],
      series: [
        {
          name: "服务分布",
          type: "pie",
          radius: ["52%", "78%"],
          center: ["35%", "48%"],
          label: { show: false },
          data: serviceDistribution.value.map((item) => ({
            name: item.serviceName || "其他服务",
            value: Number(item.count || 0),
          })),
        },
      ],
    });
  }

  if (trendChart) {
    trendChart.setOption({
      tooltip: { trigger: "axis" },
      legend: {
        top: 0,
        right: 0,
        textStyle: {
          color: "#6b7280",
          fontSize: 12,
        },
      },
      grid: {
        top: 42,
        left: 20,
        right: 16,
        bottom: 20,
        containLabel: true,
      },
      xAxis: {
        type: "category",
        boundaryGap: false,
        data: orderTrend.value.map((item) => item.date),
        axisLabel: { color: "#9ca3af" },
        axisLine: { lineStyle: { color: "#e5e7eb" } },
      },
      yAxis: [
        {
          type: "value",
          name: "订单",
          axisLabel: { color: "#9ca3af" },
          splitLine: { lineStyle: { color: "#f3f4f6" } },
        },
        {
          type: "value",
          name: "营收",
          axisLabel: { color: "#9ca3af" },
          splitLine: { show: false },
        },
      ],
      series: [
        {
          name: "订单量",
          type: "line",
          smooth: true,
          symbol: "circle",
          symbolSize: 6,
          itemStyle: { color: "#14b8a6" },
          lineStyle: { width: 3, color: "#14b8a6" },
          areaStyle: { color: "rgba(20, 184, 166, 0.18)" },
          data: orderTrend.value.map((item) => getTrendValue(item)),
        },
        {
          name: "营收",
          type: "line",
          smooth: true,
          yAxisIndex: 1,
          symbol: "circle",
          symbolSize: 6,
          itemStyle: { color: "#8b5cf6" },
          lineStyle: { width: 3, color: "#8b5cf6" },
          areaStyle: { color: "rgba(139, 92, 246, 0.14)" },
          data: revenueTrend.value.map((item) => getTrendValue(item)),
        },
      ],
    });
  }
}

function refreshView() {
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

function resizeCharts() {
  distributionChart?.resize();
  trendChart?.resize();
}

function go(path) {
  router.push(path);
}

watch(
  [orderTrend, revenueTrend, serviceDistribution],
  () => {
    nextTick(() => {
      updateCharts();
    });
  },
  { deep: true }
);

onMounted(async () => {
  await loadSchools();
  await loadData();
  window.addEventListener("resize", resizeCharts);
});

onBeforeUnmount(() => {
  distributionChart?.dispose();
  trendChart?.dispose();
  window.removeEventListener("resize", resizeCharts);
});
</script>

<style lang="scss" scoped>
.rayin-dashboard {
  min-height: calc(100vh - 140px);
  padding: 2px 0;
}

.page-intro {
  margin-bottom: 14px;

  .page-title {
    margin: 0;
    font-size: 28px;
    font-weight: 700;
    color: #111827;
    letter-spacing: 0.2px;
  }

  .page-subtitle {
    margin: 6px 0 0;
    font-size: 14px;
    color: #6b7280;
  }
}

.metrics-row {
  margin-bottom: 16px;
}

.metric-card {
  margin-bottom: 16px;
  border: 1px solid #f3f4f6;
  border-radius: 16px;

  :deep(.el-card__body) {
    padding: 16px;
  }
}

.metric-content {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.metric-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  font-size: 17px;

  &--mint {
    color: #0d9488;
    background: #ccfbf1;
  }
  &--purple {
    color: #7c3aed;
    background: #ede9fe;
  }
  &--blue {
    color: #2563eb;
    background: #dbeafe;
  }
  &--orange {
    color: #c2410c;
    background: #ffedd5;
  }
  &--red {
    color: #b91c1c;
    background: #fee2e2;
  }
  &--cyan {
    color: #0e7490;
    background: #cffafe;
  }
  &--teal {
    color: #0f766e;
    background: #ccfbf1;
  }
  &--emerald {
    color: #166534;
    background: #dcfce7;
  }
}

.metric-main {
  min-width: 0;
}

.metric-label {
  font-size: 13px;
  color: #6b7280;
  margin-bottom: 6px;
}

.metric-value {
  font-size: 34px;
  line-height: 1.05;
  font-weight: 700;
  color: #111827;
  margin-bottom: 6px;
  letter-spacing: 0.2px;
}

.metric-desc {
  font-size: 13px;
  color: #9ca3af;
}

.filter-card {
  margin-bottom: 16px;
  border-radius: 16px;
}

.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.filter-left,
.filter-right {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.filter-label {
  font-size: 14px;
  color: #6b7280;
}

.filter-control {
  width: 130px;
}

.charts-row {
  margin-bottom: 16px;
}

.panel-card {
  margin-bottom: 16px;
  border-radius: 16px;

  :deep(.el-card__header) {
    padding: 16px 20px;
    border-bottom: 1px solid #f3f4f6;
  }

  :deep(.el-card__body) {
    padding: 16px 20px 20px;
  }
}

.panel-header {
  font-size: 22px;
  font-weight: 700;
  color: #111827;
  line-height: 1;

  &.with-right {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }
}

.distribution-wrap {
  display: flex;
  align-items: stretch;
  gap: 12px;
}

.distribution-chart {
  flex: 0 0 46%;
  min-height: 320px;
}

.distribution-table {
  flex: 1;
  min-height: 320px;
}

.trend-chart {
  height: 320px;
}

.bottom-row {
  margin-bottom: 6px;
}

.activity-list {
  display: grid;
  gap: 12px;
}

.activity-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid #f3f4f6;
  border-radius: 14px;
  background: #ffffff;
}

.activity-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.activity-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  color: #0d9488;
  background: #ccfbf1;
}

.activity-title {
  font-size: 15px;
  color: #111827;
  font-weight: 600;
}

.activity-time {
  margin-top: 4px;
  font-size: 12px;
  color: #9ca3af;
}

.activity-right {
  text-align: right;
}

.activity-amount {
  font-size: 22px;
  color: #16a34a;
  font-weight: 700;
}

.activity-meta {
  margin-top: 3px;
  font-size: 12px;
  color: #9ca3af;
}

.quick-actions {
  display: grid;
  gap: 12px;
}

.quick-action {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  border: 1px solid #f3f4f6;
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    border-color: #d1fae5;
    background: #f8fffd;
  }
}

.quick-icon {
  width: 36px;
  height: 36px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 10px;

  &--mint {
    color: #0d9488;
    background: #ccfbf1;
  }
  &--blue {
    color: #2563eb;
    background: #dbeafe;
  }
  &--purple {
    color: #7c3aed;
    background: #ede9fe;
  }
  &--orange {
    color: #c2410c;
    background: #ffedd5;
  }
}

.quick-text {
  flex: 1;
  min-width: 0;
}

.quick-title {
  font-size: 15px;
  color: #111827;
  font-weight: 600;
}

.quick-desc {
  margin-top: 4px;
  font-size: 12px;
  color: #9ca3af;
}

.quick-arrow {
  color: #9ca3af;
}

@media (max-width: 1200px) {
  .distribution-wrap {
    flex-direction: column;
  }

  .distribution-chart,
  .distribution-table {
    min-height: 280px;
  }
}

@media (max-width: 768px) {
  .page-intro {
    .page-title {
      font-size: 24px;
    }
  }

  .metric-value {
    font-size: 28px;
  }

  .filter-bar {
    flex-direction: column;
    align-items: flex-start;
  }

  .filter-control {
    width: 120px;
  }
}
</style>
