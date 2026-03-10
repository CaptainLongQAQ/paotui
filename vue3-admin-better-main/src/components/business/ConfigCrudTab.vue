<template>
  <div class="config-crud-tab">
    <div class="toolbar">
      <el-space wrap>
        <el-button type="primary" @click="openDialog()">新增{{ title }}</el-button>
        <el-button @click="loadData">刷新</el-button>
      </el-space>
    </div>

    <el-table v-loading="loading" :data="rows" border>
      <el-table-column
        v-for="column in columns"
        :key="column.prop"
        :label="column.label"
        :min-width="column.minWidth || 120"
        :prop="column.prop"
        :width="column.width"
        show-overflow-tooltip
      >
        <template #default="scope">
          <span v-if="column.formatter">{{ column.formatter(scope.row, scope.row[column.prop]) }}</span>
          <span v-else-if="column.options">{{ resolveOptionLabel(column.options, scope.row[column.prop]) }}</span>
          <span v-else>{{ scope.row[column.prop] ?? "-" }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="scope">
          <el-space>
            <el-button link type="primary" @click="openDialog(scope.row)">编辑</el-button>
            <el-popconfirm title="确认删除该记录？" @confirm="handleDelete(scope.row)">
              <template #reference>
                <el-button link type="danger">删除</el-button>
              </template>
            </el-popconfirm>
          </el-space>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="form.id ? `编辑${title}` : `新增${title}`"
      :width="dialogWidth"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item
          v-for="field in fields"
          :key="field.prop"
          :label="field.label"
          :prop="field.prop"
        >
          <el-input
            v-if="!field.type || field.type === 'input'"
            v-model="form[field.prop]"
            :placeholder="field.placeholder || `请输入${field.label}`"
          />
          <el-input
            v-else-if="field.type === 'textarea'"
            v-model="form[field.prop]"
            :placeholder="field.placeholder || `请输入${field.label}`"
            :rows="field.rows || 4"
            type="textarea"
          />
          <el-input-number
            v-else-if="field.type === 'number'"
            v-model="form[field.prop]"
            :controls-position="field.controlsPosition || 'right'"
            :min="field.min ?? 0"
            :step="field.step ?? 1"
            style="width: 100%"
          />
          <el-select
            v-else-if="field.type === 'select'"
            v-model="form[field.prop]"
            clearable
            filterable
            style="width: 100%"
            :placeholder="field.placeholder || `请选择${field.label}`"
          >
            <el-option
              v-for="option in field.options || []"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
          <el-switch
            v-else-if="field.type === 'switch'"
            v-model="form[field.prop]"
            :active-value="field.activeValue ?? 1"
            :inactive-value="field.inactiveValue ?? 0"
          />
          <el-date-picker
            v-else-if="field.type === 'datetime'"
            v-model="form[field.prop]"
            style="width: 100%"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            :placeholder="field.placeholder || `请选择${field.label}`"
          />
          <el-date-picker
            v-else-if="field.type === 'date'"
            v-model="form[field.prop]"
            style="width: 100%"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="field.placeholder || `请选择${field.label}`"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { cloneData } from "@/utils/admin";

const props = defineProps({
  title: {
    type: String,
    required: true,
  },
  columns: {
    type: Array,
    default: () => [],
  },
  fields: {
    type: Array,
    default: () => [],
  },
  load: {
    type: Function,
    required: true,
  },
  create: {
    type: Function,
    required: true,
  },
  update: {
    type: Function,
    required: true,
  },
  remove: {
    type: Function,
    required: true,
  },
  beforeSubmit: {
    type: Function,
    default: (payload) => payload,
  },
  dialogWidth: {
    type: String,
    default: "620px",
  },
});

const loading = ref(false);
const dialogVisible = ref(false);
const submitting = ref(false);
const rows = ref([]);
const formRef = ref();
const form = reactive({});

const rules = computed(() => {
  const result = {};
  props.fields.forEach((field) => {
    if (field.required) {
      result[field.prop] = [
        {
          required: true,
          message: field.type === "select" ? `请选择${field.label}` : `请输入${field.label}`,
          trigger: field.type === "select" ? "change" : "blur",
        },
      ];
    }
  });
  return result;
});

function initForm(record = {}) {
  props.fields.forEach((field) => {
    form[field.prop] =
      record[field.prop] ?? field.defaultValue ?? (field.type === "switch" ? 1 : "");
  });
  form.id = record.id;
}

async function loadData() {
  loading.value = true;
  try {
    const response = await props.load();
    rows.value = response.data || [];
  } finally {
    loading.value = false;
  }
}

function openDialog(record) {
  initForm(cloneData(record));
  dialogVisible.value = true;
}

async function handleDelete(record) {
  await props.remove(record.id);
  ElMessage.success("删除成功");
  await loadData();
}

function resolveOptionLabel(options, value) {
  return options.find((item) => item.value === value)?.label || value || "-";
}

async function handleSubmit() {
  await formRef.value.validate();
  submitting.value = true;
  try {
    const payload = props.beforeSubmit(cloneData(form));
    if (form.id) {
      await props.update(form.id, payload);
      ElMessage.success("更新成功");
    } else {
      await props.create(payload);
      ElMessage.success("新增成功");
    }
    dialogVisible.value = false;
    await loadData();
  } finally {
    submitting.value = false;
  }
}

defineExpose({
  loadData,
});

onMounted(loadData);
</script>

<style lang="scss" scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 16px;
}
</style>
