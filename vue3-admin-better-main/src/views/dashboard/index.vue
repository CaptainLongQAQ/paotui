<template>
  <div class="dashboard-page">
    <el-row :gutter="16" class="stat-row">
      <el-col v-for="card in statCards" :key="card.label" :xl="4" :lg="8" :md="12" :sm="12" :xs="24">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-desc">{{ card.desc }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :lg="16" :xs="24">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>近 7 日订单趋势</span>
              <el-button text @click="loadData">刷新</el-button>
            </div>
          </template>
          <div ref="orderTrendRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :lg="8" :xs="24">
        <el-card shadow="never">
          <template #header>
            <span>服务类型分布</span>
          </template>
          <div ref="serviceDistributionRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="bottom-row">
      <el-col :lg="16" :xs="24">
        <el-card shadow="never">
          <template #header>
            <span>近 7 日成交额趋势</span>
          </template>
          <div ref="revenueTrendRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :lg="8" :xs="24">
        <el-card shadow="never">
          <template #header>
            <span>待办提醒</span>
          </template>
          <el-timeline>
            <el-timeline-item timestamp="即时处理" type="warning">
              待审核跑腿员：{{ overview.waitingAuditCount || 0 }}
            </el-timeline-item>
            <el-timeline-item timestamp="即时处理" type="danger">
              待处理投诉：{{ overview.waitingComplaintCount || 0 }}
            </el-timeline-item>
            <el-timeline-item timestamp="运营关注" type="success">
              活跃跑腿员：{{ overview.activeRunnerCount || 0 }}
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import * as echarts from "echarts";
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from "vue";
import {
  getDashboardOverview,
  getOrderTrend,
  getRevenueTrend,
  getServiceDistribution,
} from "@/api/admin";
import { formatMoney } from "@/utils/admin";

const overview = ref({});
const orderTrend = ref([]);
const revenueTrend = ref([]);
const serviceDistribution = ref([]);

const orderTrendRef = ref();
const revenueTrendRef = ref();
const serviceDistributionRef = ref();

let orderTrendChart;
let revenueTrendChart;
let serviceDistributionChart;

const statCards = computed(() => [
  {
    label: "今日订单",
    value: overview.value.todayOrderCount || 0,
    desc: "当日新增有效订单量",
  },
  {
    label: "今日成交额",
    value: formatMoney(overview.value.todayRevenue),
    desc: "已支付订单收入",
  },
  {
    label: "活跃跑腿员",
    value: overview.value.activeRunnerCount || 0,
    desc: "当前可接单跑腿员",
  },
  {
    label: "待审核申请",
    value: overview.value.waitingAuditCount || 0,
    desc: "待审核跑腿员申请",
  },
  {
    label: "待处理投诉",
    value: overview.value.waitingComplaintCount || 0,
    desc: "需跟进售后问题",
  },
  {
    label: "平台注册用户",
    value: overview.value.totalUserCount || 0,
    desc: "累计注册用户规模",
  },
]);

async function loadData() {
  const [overviewRes, orderRes, revenueRes, distributionRes] = await Promise.all([
    getDashboardOverview(),
    getOrderTrend(),
    getRevenueTrend(),
    getServiceDistribution(),
  ]);
  overview.value = overviewRes.data || {};
  orderTrend.value = orderRes.data || [];
  revenueTrend.value = revenueRes.data || [];
  serviceDistribution.value = distributionRes.data || [];
  await nextTick();
  renderCharts();
}

function renderCharts() {
  orderTrendChart = echarts.init(orderTrendRef.value);
  revenueTrendChart = echarts.init(revenueTrendRef.value);
  serviceDistributionChart = echarts.init(serviceDistributionRef.value);

  orderTrendChart.setOption({
    tooltip: { trigger: "axis" },
    xAxis: { type: "category", data: orderTrend.value.map((item) => item.date) },
    yAxis: { type: "value" },
    series: [
      {
        name: "订单量",
        type: "line",
        smooth: true,
        data: orderTrend.value.map((item) => item.count),
        areaStyle: { opacity: 0.1 },
      },
    ],
  });

  revenueTrendChart.setOption({
    tooltip: { trigger: "axis" },
    xAxis: { type: "category", data: revenueTrend.value.map((item) => item.date) },
    yAxis: { type: "value" },
    series: [
      {
        name: "成交额",
        type: "bar",
        itemStyle: { color: "#409EFF" },
        data: revenueTrend.value.map((item) => item.amount),
      },
    ],
  });

  serviceDistributionChart.setOption({
    tooltip: { trigger: "item" },
    series: [
      {
        type: "pie",
        radius: ["35%", "70%"],
        data: serviceDistribution.value.map((item) => ({
          name: item.serviceName,
          value: item.count,
        })),
      },
    ],
  });
}

function resizeCharts() {
  orderTrendChart?.resize();
  revenueTrendChart?.resize();
  serviceDistributionChart?.resize();
}

onMounted(async () => {
  await loadData();
  window.addEventListener("resize", resizeCharts);
});

onBeforeUnmount(() => {
  orderTrendChart?.dispose();
  revenueTrendChart?.dispose();
  serviceDistributionChart?.dispose();
  window.removeEventListener("resize", resizeCharts);
});
</script>

<style lang="scss" scoped>
.stat-row,
.bottom-row {
  margin-bottom: 16px;
}

.stat-card {
  margin-bottom: 16px;

  .stat-label {
    color: #909399;
    font-size: 14px;
  }

  .stat-value {
    margin: 12px 0 8px;
    color: #1f2329;
    font-size: 28px;
    font-weight: 700;
  }

  .stat-desc {
    color: #909399;
    font-size: 13px;
  }
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.chart-box {
  height: 320px;
}
</style>
