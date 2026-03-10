import dayjs from "dayjs";

export function formatDateTime(value, pattern = "YYYY-MM-DD HH:mm:ss") {
  if (!value) return "-";
  const date = dayjs(value);
  return date.isValid() ? date.format(pattern) : String(value);
}

export function formatMoney(value) {
  const amount = Number(value || 0);
  return `¥${amount.toFixed(2)}`;
}

export function formatPercent(value) {
  if (value === null || value === undefined || value === "") return "-";
  return `${Number(value).toFixed(2)}%`;
}

export function getPageData(response) {
  return {
    records: response?.data?.records || [],
    total: response?.data?.total || 0,
    pageNum: response?.data?.pageNum || 1,
    pageSize: response?.data?.pageSize || 10,
  };
}

export function buildOptions(list, labelKey = "label", valueKey = "value") {
  return (list || []).map((item) => ({
    label: item[labelKey],
    value: item[valueKey],
  }));
}

export function exportJson(filename, data) {
  const blob = new Blob([JSON.stringify(data, null, 2)], {
    type: "application/json;charset=utf-8",
  });
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = filename;
  link.click();
  URL.revokeObjectURL(link.href);
}

export function cloneData(data) {
  return JSON.parse(JSON.stringify(data || {}));
}

export function resolveListLabel(list, value, labelKey = "label", valueKey = "value") {
  return list.find((item) => item[valueKey] === value)?.[labelKey] || "-";
}

export function exportCsv(filename, rows, columns) {
  const headers = columns.map((item) => item.label)
  const keys = columns.map((item) => item.key)
  const escapeCell = (value) => {
    const text = value === null || value === undefined ? '' : String(value)
    return `"${text.replace(/"/g, '""')}"`
  }
  const csv = [headers.map(escapeCell).join(','), ...(rows || []).map((row) => keys.map((key) => escapeCell(row?.[key])).join(','))].join('\n')
  const blob = new Blob([`\uFEFF${csv}`], { type: 'text/csv;charset=utf-8;' })
  const link = document.createElement('a')
  link.href = URL.createObjectURL(blob)
  link.download = filename
  link.click()
  URL.revokeObjectURL(link.href)
}