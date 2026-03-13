<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="学校配置" name="schools">
          <config-crud-tab
            title="学校"
            :columns="schoolColumns"
            :fields="schoolFields"
            :load="getSchools"
            :create="wrapCreateSchool"
            :update="wrapUpdateSchool"
            :remove="wrapDeleteSchool"
          />
        </el-tab-pane>
        <el-tab-pane label="校区配置" name="campuses">
          <config-crud-tab
            title="校区"
            :columns="campusColumns"
            :fields="campusFields"
            :load="getCampuses"
            :create="wrapCreateCampus"
            :update="wrapUpdateCampus"
            :remove="wrapDeleteCampus"
          />
        </el-tab-pane>
        <el-tab-pane label="区域配置" name="areas">
          <config-crud-tab
            title="区域"
            :columns="areaColumns"
            :fields="areaFields"
            :load="getAreas"
            :create="wrapCreateArea"
            :update="wrapUpdateArea"
            :remove="wrapDeleteArea"
          />
        </el-tab-pane>
        <el-tab-pane label="楼栋配置" name="buildings">
          <config-crud-tab
            title="楼栋"
            :columns="buildingColumns"
            :fields="buildingFields"
            :load="getBuildings"
            :create="wrapCreateBuilding"
            :update="wrapUpdateBuilding"
            :remove="wrapDeleteBuilding"
          />
        </el-tab-pane>
        <el-tab-pane label="服务类型" name="serviceTypes">
          <config-crud-tab
            title="服务类型"
            :columns="serviceTypeColumns"
            :fields="serviceTypeFields"
            :load="getServiceTypes"
            :create="wrapCreateServiceType"
            :update="wrapUpdateServiceType"
            :remove="wrapDeleteServiceType"
          />
        </el-tab-pane>
        <el-tab-pane label="价格规则" name="pricingRules">
          <config-crud-tab
            title="价格规则"
            :columns="pricingRuleColumns"
            :fields="pricingRuleFields"
            :load="getPricingRules"
            :create="wrapCreatePricingRule"
            :update="wrapUpdatePricingRule"
            :remove="wrapDeletePricingRule"
          />
        </el-tab-pane>
        <el-tab-pane label="公告管理" name="notices">
          <config-crud-tab
            title="公告"
            :columns="noticeColumns"
            :fields="noticeFields"
            :load="getNotices"
            :create="createNotice"
            :update="updateNotice"
            :remove="deleteNotice"
          />
        </el-tab-pane>
        <el-tab-pane label="轮播图管理" name="banners">
          <config-crud-tab
            title="轮播图"
            :columns="bannerColumns"
            :fields="bannerFields"
            :load="getBanners"
            :create="createBanner"
            :update="updateBanner"
            :remove="deleteBanner"
          />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { computed, ref } from "vue";
import ConfigCrudTab from "@/components/business/ConfigCrudTab.vue";
import {
  createArea,
  createBanner,
  createBuilding,
  createCampus,
  createNotice,
  createPricingRule,
  createSchool,
  createServiceType,
  deleteArea,
  deleteBanner,
  deleteBuilding,
  deleteCampus,
  deleteNotice,
  deletePricingRule,
  deleteSchool,
  deleteServiceType,
  getAreas,
  getBanners,
  getBuildings,
  getCampuses,
  getNotices,
  getPricingRules,
  getSchools,
  getServiceTypes,
  updateArea,
  updateBanner,
  updateBuilding,
  updateCampus,
  updateNotice,
  updatePricingRule,
  updateSchool,
  updateServiceType,
} from "@/api/admin";
import { buildOptions, formatDateTime, formatMoney, resolveListLabel } from "@/utils/admin";

const activeTab = ref("schools");
const schoolList = ref([]);
const campusList = ref([]);
const areaList = ref([]);
const serviceTypeList = ref([]);

async function loadLookups() {
  const [schoolRes, campusRes, areaRes, serviceTypeRes] = await Promise.all([
    getSchools(),
    getCampuses(),
    getAreas(),
    getServiceTypes(),
  ]);
  schoolList.value = schoolRes.data || [];
  campusList.value = campusRes.data || [];
  areaList.value = areaRes.data || [];
  serviceTypeList.value = serviceTypeRes.data || [];
}

const statusOptions = [
  { label: "启用", value: 1 },
  { label: "停用", value: 0 },
];

const schoolOptions = computed(() => buildOptions(schoolList.value, "schoolName", "id"));
const campusOptions = computed(() => buildOptions(campusList.value, "campusName", "id"));
const areaOptions = computed(() => buildOptions(areaList.value, "areaName", "id"));
const serviceTypeOptions = computed(() => buildOptions(serviceTypeList.value, "serviceName", "id"));

const schoolColumns = [
  { prop: "schoolCode", label: "学校编码" },
  { prop: "schoolName", label: "学校名称" },
  { prop: "status", label: "状态", options: statusOptions },
  { prop: "updatedTime", label: "更新时间", formatter: (_row, value) => formatDateTime(value) },
];
const schoolFields = [
  { prop: "schoolName", label: "学校名称", required: true },
  { prop: "mainCampusName", label: "主校区名称", placeholder: "不填则默认“学校名+主校区”" },
  { prop: "cityName", label: "城市" },
  { prop: "status", label: "状态", type: "select", options: statusOptions, defaultValue: 1 },
];

const campusColumns = [
  { prop: "schoolId", label: "所属学校", formatter: (_row, value) => resolveListLabel(schoolOptions.value, value) },
  { prop: "campusCode", label: "校区编码" },
  { prop: "campusName", label: "校区名称" },
  { prop: "cityName", label: "城市" },
  { prop: "status", label: "状态", options: statusOptions },
  { prop: "updatedTime", label: "更新时间", formatter: (_row, value) => formatDateTime(value) },
];
const campusFields = computed(() => [
  { prop: "schoolId", label: "所属学校", type: "select", options: schoolOptions.value, required: true },
  { prop: "campusName", label: "校区名称", required: true },
  { prop: "cityName", label: "城市" },
  { prop: "status", label: "状态", type: "select", options: statusOptions, required: true, defaultValue: 1 },
]);

const areaColumns = [
  { prop: "campusId", label: "所属校区", formatter: (_row, value) => resolveListLabel(campusOptions.value, value) },
  { prop: "areaCode", label: "区域编码" },
  { prop: "areaName", label: "区域名称" },
  { prop: "areaType", label: "区域类型" },
  { prop: "status", label: "状态", options: statusOptions },
];
const areaFields = computed(() => [
  { prop: "campusId", label: "所属校区", type: "select", options: campusOptions.value, required: true },
  { prop: "areaName", label: "区域名称", required: true },
  { prop: "areaType", label: "区域类型", required: true },
  { prop: "sortNo", label: "排序", type: "number", defaultValue: 0 },
  { prop: "status", label: "状态", type: "select", options: statusOptions, defaultValue: 1 },
]);

const buildingColumns = [
  { prop: "campusId", label: "校区", formatter: (_row, value) => resolveListLabel(campusOptions.value, value) },
  { prop: "areaId", label: "区域", formatter: (_row, value) => resolveListLabel(areaOptions.value, value) },
  { prop: "buildingCode", label: "楼栋编码" },
  { prop: "buildingName", label: "楼栋名称" },
  { prop: "buildingType", label: "楼栋类型" },
  { prop: "floorCount", label: "楼层数" },
];
const buildingFields = computed(() => [
  { prop: "campusId", label: "所属校区", type: "select", options: campusOptions.value, required: true },
  { prop: "areaId", label: "所属区域", type: "select", options: areaOptions.value, required: true },
  { prop: "buildingName", label: "楼栋名称", required: true },
  { prop: "buildingType", label: "楼栋类型", required: true },
  { prop: "floorCount", label: "楼层数", type: "number", defaultValue: 1 },
  { prop: "addressDetail", label: "详细地址", type: "textarea" },
  { prop: "status", label: "状态", type: "select", options: statusOptions, defaultValue: 1 },
]);

const serviceTypeColumns = [
  { prop: "serviceCode", label: "服务编码" },
  { prop: "serviceName", label: "服务名称" },
  { prop: "sortNo", label: "排序" },
  { prop: "status", label: "状态", options: statusOptions },
];
const serviceTypeFields = [
  { prop: "serviceName", label: "服务名称", required: true },
  { prop: "sortNo", label: "排序", type: "number", defaultValue: 0 },
  { prop: "status", label: "状态", type: "select", options: statusOptions, defaultValue: 1 },
];

const pricingRuleColumns = [
  { prop: "campusId", label: "校区", formatter: (_row, value) => resolveListLabel(campusOptions.value, value) },
  { prop: "serviceTypeId", label: "服务类型", formatter: (_row, value) => resolveListLabel(serviceTypeOptions.value, value) },
  { prop: "ruleName", label: "规则名称" },
  { prop: "baseFee", label: "基础费", formatter: (_row, value) => formatMoney(value) },
  { prop: "nightFee", label: "夜间费", formatter: (_row, value) => formatMoney(value) },
  { prop: "peakFee", label: "高峰费", formatter: (_row, value) => formatMoney(value) },
];
const pricingRuleFields = computed(() => [
  { prop: "campusId", label: "校区", type: "select", options: campusOptions.value, required: true },
  { prop: "serviceTypeId", label: "服务类型", type: "select", options: serviceTypeOptions.value, required: true },
  { prop: "ruleName", label: "规则名称", required: true },
  { prop: "baseFee", label: "基础费", type: "number", required: true, defaultValue: 0 },
  { prop: "nightFee", label: "夜间费", type: "number", defaultValue: 0 },
  { prop: "peakFee", label: "高峰费", type: "number", defaultValue: 0 },
  { prop: "urgentFee", label: "加急费", type: "number", defaultValue: 0 },
  { prop: "minAmount", label: "起送价", type: "number", defaultValue: 0 },
  { prop: "status", label: "状态", type: "select", options: statusOptions, defaultValue: 1 },
]);

const noticeColumns = [
  { prop: "title", label: "公告标题" },
  { prop: "noticeType", label: "公告类型" },
  { prop: "status", label: "状态", options: statusOptions },
  { prop: "publishTime", label: "发布时间", formatter: (_row, value) => formatDateTime(value) },
];
const noticeFields = [
  { prop: "title", label: "公告标题", required: true },
  { prop: "noticeType", label: "公告类型", required: true },
  { prop: "content", label: "公告内容", type: "textarea", required: true },
  { prop: "status", label: "状态", type: "select", options: statusOptions, defaultValue: 1 },
];

const bannerColumns = [
  { prop: "title", label: "轮播图标题" },
  { prop: "imageUrl", label: "图片地址" },
  { prop: "linkType", label: "链接类型" },
  { prop: "linkValue", label: "链接值" },
  { prop: "status", label: "状态", options: statusOptions },
];
const bannerFields = [
  { prop: "title", label: "标题", required: true },
  { prop: "imageUrl", label: "图片地址", required: true },
  { prop: "linkType", label: "链接类型", required: true },
  { prop: "linkValue", label: "链接值" },
  { prop: "sortNo", label: "排序", type: "number", defaultValue: 0 },
  { prop: "status", label: "状态", type: "select", options: statusOptions, defaultValue: 1 },
];

async function wrapCreateSchool(data) { await createSchool(data); await loadLookups(); }
async function wrapUpdateSchool(id, data) { await updateSchool(id, data); await loadLookups(); }
async function wrapDeleteSchool(id) { await deleteSchool(id); await loadLookups(); }

async function wrapCreateCampus(data) { await createCampus(data); await loadLookups(); }
async function wrapUpdateCampus(id, data) { await updateCampus(id, data); await loadLookups(); }
async function wrapDeleteCampus(id) { await deleteCampus(id); await loadLookups(); }

async function wrapCreateArea(data) { await createArea(data); await loadLookups(); }
async function wrapUpdateArea(id, data) { await updateArea(id, data); await loadLookups(); }
async function wrapDeleteArea(id) { await deleteArea(id); await loadLookups(); }

async function wrapCreateBuilding(data) { await createBuilding(data); await loadLookups(); }
async function wrapUpdateBuilding(id, data) { await updateBuilding(id, data); await loadLookups(); }
async function wrapDeleteBuilding(id) { await deleteBuilding(id); await loadLookups(); }

async function wrapCreateServiceType(data) { await createServiceType(data); await loadLookups(); }
async function wrapUpdateServiceType(id, data) { await updateServiceType(id, data); await loadLookups(); }
async function wrapDeleteServiceType(id) { await deleteServiceType(id); await loadLookups(); }

async function wrapCreatePricingRule(data) { await createPricingRule(data); await loadLookups(); }
async function wrapUpdatePricingRule(id, data) { await updatePricingRule(id, data); await loadLookups(); }
async function wrapDeletePricingRule(id) { await deletePricingRule(id); await loadLookups(); }

loadLookups();
</script>
