<template>
  <div class="page-container system-page">
    <el-row :gutter="16" class="top-row">
      <el-col :lg="12" :xs="24">
        <el-card shadow="never">
          <template #header><span>当前账号</span></template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="用户名">{{ profile?.username || '-' }}</el-descriptions-item>
            <el-descriptions-item label="昵称">{{ profile?.nickname || '-' }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ profile?.phone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="邮箱">{{ profile?.email || '-' }}</el-descriptions-item>
            <el-descriptions-item label="角色编码" :span="2">{{ (profile?.roleCodes || []).join('、') || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :lg="12" :xs="24">
        <el-card shadow="never">
          <template #header><span>修改密码</span></template>
          <el-form :model="passwordForm" label-width="100px">
            <el-form-item label="原密码"><el-input v-model="passwordForm.oldPassword" show-password /></el-form-item>
            <el-form-item label="新密码"><el-input v-model="passwordForm.newPassword" show-password /></el-form-item>
            <el-form-item>
              <el-button type="primary" @click="submitPassword">更新密码</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="管理员" name="admins">
          <div class="toolbar-row">
            <el-button type="success" @click="openAdminDialog()">新增管理员</el-button>
            <el-button @click="loadAdmins">刷新</el-button>
          </div>
          <el-table v-loading="adminLoading" :data="admins" border>
            <el-table-column prop="username" label="用户名" min-width="120" />
            <el-table-column prop="nickname" label="昵称" min-width="120" />
            <el-table-column prop="phone" label="手机号" min-width="140" />
            <el-table-column prop="email" label="邮箱" min-width="180" />
            <el-table-column prop="schoolName" label="所属学校" min-width="140" />
            <el-table-column prop="status" label="状态" min-width="90" />
            <el-table-column label="角色" min-width="220">
              <template #default="scope">{{ (scope.row.roles || []).map((item) => item.roleName).join('、') || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="scope">
                <el-space>
                  <el-button link type="primary" @click="openAdminDialog(scope.row)">编辑</el-button>
                  <el-button link type="success" @click="openAdminRoles(scope.row)">授权角色</el-button>
                </el-space>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination
              v-model:current-page="adminQuery.pageNum"
              v-model:page-size="adminQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="adminTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadAdmins"
              @size-change="loadAdmins"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="角色" name="roles">
          <div class="toolbar-row">
            <el-button type="success" @click="openRoleDialog()">新增角色</el-button>
            <el-button @click="loadRoles">刷新</el-button>
          </div>
          <el-table v-loading="roleLoading" :data="roles" border>
            <el-table-column prop="roleCode" label="角色编码" min-width="140" />
            <el-table-column prop="roleName" label="角色名称" min-width="140" />
            <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" min-width="90" />
            <el-table-column label="菜单数" min-width="90">
              <template #default="scope">{{ scope.row.menuIds?.length || 0 }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" fixed="right">
              <template #default="scope">
                <el-space>
                  <el-button link type="success" @click="openRoleMenus(scope.row)">菜单授权</el-button>
                </el-space>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="菜单权限" name="menus">
          <el-table v-loading="menuLoading" :data="menus" border>
            <el-table-column prop="menuName" label="菜单名称" min-width="140" />
            <el-table-column prop="path" label="路由路径" min-width="160" />
            <el-table-column prop="component" label="组件标识" min-width="160" />
            <el-table-column prop="permissionCode" label="权限编码" min-width="180" />
            <el-table-column prop="icon" label="图标" min-width="100" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="系统参数" name="params">
          <div class="toolbar-row">
            <el-button type="primary" @click="submitParams">保存参数</el-button>
            <el-button @click="loadParams">刷新</el-button>
          </div>
          <el-table v-loading="paramLoading" :data="paramsList" border>
            <el-table-column prop="paramKey" label="参数键" min-width="220" />
            <el-table-column prop="paramName" label="参数名" min-width="160" />
            <el-table-column label="参数值" min-width="220">
              <template #default="scope">
                <el-input v-model="scope.row.paramValue" />
              </template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="220" show-overflow-tooltip />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="消息模板" name="templates">
          <div class="toolbar-row">
            <el-button type="success" @click="openTemplateDialog()">新增模板</el-button>
            <el-button @click="loadTemplates">刷新</el-button>
          </div>
          <el-table v-loading="templateLoading" :data="templates" border>
            <el-table-column prop="templateCode" label="模板编码" min-width="160" />
            <el-table-column prop="templateName" label="模板名称" min-width="160" />
            <el-table-column prop="content" label="模板内容" min-width="260" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" min-width="90" />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="openTemplateDialog(scope.row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="操作日志" name="operLogs">
          <el-table v-loading="operLoading" :data="operLogs" border>
            <el-table-column prop="moduleName" label="模块" min-width="120" />
            <el-table-column prop="bizType" label="业务类型" min-width="160" />
            <el-table-column prop="requestUri" label="请求地址" min-width="220" show-overflow-tooltip />
            <el-table-column prop="successFlag" label="结果" min-width="80" />
            <el-table-column prop="createdTime" label="时间" min-width="170">
              <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination
              v-model:current-page="operQuery.pageNum"
              v-model:page-size="operQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="operTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadOperLogs"
              @size-change="loadOperLogs"
            />
          </div>
        </el-tab-pane>

        <el-tab-pane label="登录日志" name="loginLogs">
          <el-table v-loading="loginLogLoading" :data="loginLogs" border>
            <el-table-column prop="username" label="用户名" min-width="140" />
            <el-table-column prop="successFlag" label="结果" min-width="80" />
            <el-table-column prop="failReason" label="失败原因" min-width="180" />
            <el-table-column prop="createdTime" label="时间" min-width="170">
              <template #default="scope">{{ formatDateTime(scope.row.createdTime) }}</template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination
              v-model:current-page="loginQuery.pageNum"
              v-model:page-size="loginQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="loginTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadLoginLogs"
              @size-change="loadLoginLogs"
            />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="adminDialogVisible" :title="adminForm.id ? '编辑管理员' : '新增管理员'" width="560px">
      <el-form :model="adminForm" label-width="100px">
        <el-form-item label="用户名"><el-input v-model="adminForm.username" :disabled="!!adminForm.id" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="adminForm.password" placeholder="新增时必填，至少6位" /></el-form-item>
        <el-form-item label="昵称"><el-input v-model="adminForm.nickname" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="adminForm.phone" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="adminForm.email" /></el-form-item>
        <el-form-item v-if="isSuperAdmin" label="所属学校">
          <el-select
            v-model="adminForm.schoolId"
            clearable
            filterable
            style="width: 100%"
            placeholder="请选择学校"
          >
            <el-option
              v-for="school in schoolOptions"
              :key="school.id"
              :label="school.schoolName"
              :value="school.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="adminForm.status" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="adminForm.roleIds" multiple style="width: 100%">
            <el-option v-for="role in roles" :key="role.id" :label="role.roleName" :value="role.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adminDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAdmin">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="roleDialogVisible" :title="roleForm.id ? '编辑角色' : '新增角色'" width="520px">
      <el-form :model="roleForm" label-width="100px">
        <el-form-item label="角色编码"><el-input v-model="roleForm.roleCode" /></el-form-item>
        <el-form-item label="角色名称"><el-input v-model="roleForm.roleName" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="roleForm.status" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="roleForm.remark" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRole">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="roleMenusVisible" title="菜单授权" width="560px">
      <el-checkbox-group v-model="roleMenuIds">
        <el-space wrap>
          <el-checkbox v-for="menu in menus" :key="menu.id" :label="menu.id">{{ menu.menuName }}</el-checkbox>
        </el-space>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="roleMenusVisible = false">取消</el-button>
        <el-button type="primary" @click="submitRoleMenus">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="templateDialogVisible" :title="templateForm.id ? '编辑消息模板' : '新增消息模板'" width="560px">
      <el-form :model="templateForm" label-width="100px">
        <el-form-item label="模板编码"><el-input v-model="templateForm.templateCode" /></el-form-item>
        <el-form-item label="模板名称"><el-input v-model="templateForm.templateName" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="templateForm.status" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="模板内容"><el-input v-model="templateForm.content" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="templateDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitTemplate">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from "vue";
import { useStore } from "vuex";
import { ElMessage } from "element-plus";
import {
  assignAdminRoles,
  assignRoleMenus,
  createAdmin,
  createMessageTemplate,
  createRole,
  getAdminPage,
  getLoginLogPage,
  getMenus,
  getMessageTemplates,
  getOperLogPage,
  getParams,
  getSchools,
  getRoleMenus,
  getRoles,
  updateAdmin,
  updateMessageTemplate,
  updateParams,
  updatePassword,
} from "@/api/admin";
import { cloneData, formatDateTime, getPageData } from "@/utils/admin";

const store = useStore();
const profile = computed(() => store.getters["user/profile"]);
const isSuperAdmin = computed(() => !!profile.value?.superAdmin);

const activeTab = ref("admins");
const adminLoading = ref(false);
const roleLoading = ref(false);
const menuLoading = ref(false);
const paramLoading = ref(false);
const templateLoading = ref(false);
const operLoading = ref(false);
const loginLogLoading = ref(false);

const admins = ref([]);
const roles = ref([]);
const schoolOptions = ref([]);
const superAdminRoleIds = computed(() =>
  (roles.value || [])
    .filter((item) => item?.roleCode === "SUPER_ADMIN")
    .map((item) => Number(item.id))
);
const menus = ref([]);
const paramsList = ref([]);
const templates = ref([]);
const operLogs = ref([]);
const loginLogs = ref([]);

const adminTotal = ref(0);
const operTotal = ref(0);
const loginTotal = ref(0);

const adminDialogVisible = ref(false);
const roleDialogVisible = ref(false);
const roleMenusVisible = ref(false);
const templateDialogVisible = ref(false);

const currentRoleId = ref();
const roleMenuIds = ref([]);

const passwordForm = reactive({ oldPassword: "", newPassword: "" });
const adminQuery = reactive({ pageNum: 1, pageSize: 10 });
const operQuery = reactive({ pageNum: 1, pageSize: 10 });
const loginQuery = reactive({ pageNum: 1, pageSize: 10 });

const adminForm = reactive({
  id: undefined,
  username: "",
  password: "",
  nickname: "",
  phone: "",
  email: "",
  schoolId: undefined,
  status: 1,
  roleIds: [],
});
const roleForm = reactive({ id: undefined, roleCode: "", roleName: "", status: 1, remark: "" });
const templateForm = reactive({ id: undefined, templateCode: "", templateName: "", content: "", status: 1 });

async function loadAdmins() {
  adminLoading.value = true;
  try {
    const response = await getAdminPage(adminQuery);
    const page = getPageData(response);
    admins.value = page.records;
    adminTotal.value = page.total;
  } finally {
    adminLoading.value = false;
  }
}

async function loadRoles() {
  roleLoading.value = true;
  try {
    const response = await getRoles();
    roles.value = response.data || [];
  } finally {
    roleLoading.value = false;
  }
}

async function loadSchools() {
  if (!isSuperAdmin.value) {
    schoolOptions.value = [];
    return;
  }
  const response = await getSchools();
  schoolOptions.value = response.data || [];
}

async function loadMenus() {
  menuLoading.value = true;
  try {
    const response = await getMenus();
    menus.value = response.data || [];
  } finally {
    menuLoading.value = false;
  }
}

async function loadParams() {
  paramLoading.value = true;
  try {
    const response = await getParams();
    paramsList.value = response.data || [];
  } finally {
    paramLoading.value = false;
  }
}

async function loadTemplates() {
  templateLoading.value = true;
  try {
    const response = await getMessageTemplates();
    templates.value = response.data || [];
  } finally {
    templateLoading.value = false;
  }
}

async function loadOperLogs() {
  operLoading.value = true;
  try {
    const response = await getOperLogPage(operQuery);
    const page = getPageData(response);
    operLogs.value = page.records;
    operTotal.value = page.total;
  } finally {
    operLoading.value = false;
  }
}

async function loadLoginLogs() {
  loginLogLoading.value = true;
  try {
    const response = await getLoginLogPage(loginQuery);
    const page = getPageData(response);
    loginLogs.value = page.records;
    loginTotal.value = page.total;
  } finally {
    loginLogLoading.value = false;
  }
}

function hasSuperAdminRole(roleIds) {
  if (!Array.isArray(roleIds) || !roleIds.length) return false;
  const roleIdSet = new Set(superAdminRoleIds.value);
  return roleIds.some((item) => roleIdSet.has(Number(item)));
}

function openAdminDialog(row) {
  if (isSuperAdmin.value && !schoolOptions.value.length) {
    loadSchools();
  }
  Object.assign(
    adminForm,
    row
      ? {
          id: row.id,
          username: row.username,
          password: "",
          nickname: row.nickname,
          phone: row.phone,
          email: row.email,
          schoolId: row.schoolId,
          status: row.status,
          roleIds: (row.roles || []).map((item) => item.id),
        }
      : {
          id: undefined,
          username: "",
          password: "",
          nickname: "",
          phone: "",
          email: "",
          schoolId: profile.value?.schoolId,
          status: 1,
          roleIds: [],
        }
  );
  adminDialogVisible.value = true;
}

const openAdminRoles = openAdminDialog;

async function submitAdmin() {
  const payload = cloneData(adminForm);
  if (!adminForm.id) {
    const username = String(payload.username || "").trim();
    const password = String(payload.password || "").trim();
    if (username.length < 6) {
      ElMessage.warning("管理员账号长度不能少于6位");
      return;
    }
    if (password.length < 6) {
      ElMessage.warning("管理员密码长度不能少于6位");
      return;
    }
  } else if (payload.password && String(payload.password).trim().length < 6) {
    ElMessage.warning("管理员密码长度不能少于6位");
    return;
  }
  if (!isSuperAdmin.value) {
    delete payload.schoolId;
  }
  if (
    isSuperAdmin.value &&
    !hasSuperAdminRole(payload.roleIds) &&
    (payload.schoolId === undefined || payload.schoolId === null || payload.schoolId === "")
  ) {
    ElMessage.warning("普通管理员必须选择所属学校");
    return;
  }
  if (adminForm.id) {
    const { roleIds, ...updatePayload } = payload;
    if (!updatePayload.password) delete updatePayload.password;
    await updateAdmin(adminForm.id, updatePayload);
    await assignAdminRoles(adminForm.id, { roleIds });
    ElMessage.success("管理员更新成功");
  } else {
    await createAdmin(payload);
    ElMessage.success("管理员创建成功");
  }
  adminDialogVisible.value = false;
  await loadAdmins();
}

function openRoleDialog(row) {
  Object.assign(
    roleForm,
    row
      ? {
          id: row.id,
          roleCode: row.roleCode,
          roleName: row.roleName,
          status: row.status,
          remark: row.remark,
        }
      : { id: undefined, roleCode: "", roleName: "", status: 1, remark: "" }
  );
  roleDialogVisible.value = true;
}

async function submitRole() {
  if (roleForm.id) {
    ElMessage.warning("当前后端暂未提供角色编辑接口，请使用菜单授权功能");
    return;
  }
  const roleCode = (roleForm.roleCode || "").trim();
  const roleName = (roleForm.roleName || "").trim();
  if (!roleCode) {
    ElMessage.warning("请输入角色编码");
    return;
  }
  if (!roleName) {
    ElMessage.warning("请输入角色名称");
    return;
  }
  await createRole({
    ...cloneData(roleForm),
    roleCode,
    roleName,
  });
  ElMessage.success("角色保存成功");
  roleDialogVisible.value = false;
  await loadRoles();
}

async function openRoleMenus(row) {
  currentRoleId.value = row.id;
  const response = await getRoleMenus(row.id);
  roleMenuIds.value = response.data?.menuIds || [];
  roleMenusVisible.value = true;
}

async function submitRoleMenus() {
  await assignRoleMenus(currentRoleId.value, { menuIds: roleMenuIds.value });
  ElMessage.success("菜单授权成功");
  roleMenusVisible.value = false;
  await loadRoles();
}

async function submitParams() {
  await updateParams(cloneData(paramsList.value));
  ElMessage.success("系统参数已保存");
  await loadParams();
}

function openTemplateDialog(row) {
  Object.assign(
    templateForm,
    row
      ? cloneData(row)
      : { id: undefined, templateCode: "", templateName: "", content: "", status: 1 }
  );
  templateDialogVisible.value = true;
}

async function submitTemplate() {
  const payload = cloneData(templateForm);
  delete payload.id;
  if (templateForm.id) {
    await updateMessageTemplate(templateForm.id, payload);
    ElMessage.success("模板更新成功");
  } else {
    await createMessageTemplate(payload);
    ElMessage.success("模板创建成功");
  }
  templateDialogVisible.value = false;
  await loadTemplates();
}

async function submitPassword() {
  await updatePassword(cloneData(passwordForm));
  ElMessage.success("密码修改成功，请重新登录验证");
  passwordForm.oldPassword = "";
  passwordForm.newPassword = "";
}

loadAdmins();
loadRoles();
loadSchools();
loadMenus();
loadParams();
loadTemplates();
loadOperLogs();
loadLoginLogs();
</script>

<style lang="scss" scoped>
.top-row {
  margin-bottom: 16px;
}

.toolbar-row {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
