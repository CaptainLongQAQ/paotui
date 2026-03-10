package com.yule.admin.mapper.support;

import java.util.Map;
import java.util.stream.Collectors;
import org.apache.ibatis.builder.annotation.ProviderContext;

public class TableSqlProvider {

    public String countAll(ProviderContext context) {
        return "SELECT COUNT(*) FROM " + resolveTable(context);
    }

    public String selectAll(ProviderContext context) {
        return "SELECT * FROM " + resolveTable(context);
    }

    public String selectById(ProviderContext context) {
        return "SELECT * FROM " + resolveTable(context) + " WHERE id = #{id}";
    }

    @SuppressWarnings("unchecked")
    public String insert(Map<String, Object> params, ProviderContext context) {
        String table = resolveTable(context);
        Map<String, Object> data = (Map<String, Object>) params.get("data");
        var entries = data.keySet().stream()
            .filter(key -> data.get(key) != null)
            .filter(key -> !"id".equals(key))
            .toList();
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("插入数据不能为空");
        }
        String columns = entries.stream().collect(Collectors.joining(", "));
        String values = entries.stream().map(key -> "#{data." + key + "}").collect(Collectors.joining(", "));
        return "INSERT INTO " + table + " (" + columns + ") VALUES (" + values + ")";
    }

    @SuppressWarnings("unchecked")
    public String updateById(Map<String, Object> params, ProviderContext context) {
        String table = resolveTable(context);
        Map<String, Object> data = (Map<String, Object>) params.get("data");
        String sets = data.keySet().stream()
            .filter(key -> data.get(key) != null)
            .filter(key -> !"id".equals(key))
            .map(key -> key + " = #{data." + key + "}")
            .collect(Collectors.joining(", "));
        if (sets.isBlank()) {
            throw new IllegalArgumentException("更新字段不能为空");
        }
        return "UPDATE " + table + " SET " + sets + " WHERE id = #{id}";
    }

    public String deleteById(ProviderContext context) {
        return "DELETE FROM " + resolveTable(context) + " WHERE id = #{id}";
    }

    private String resolveTable(ProviderContext context) {
        TableName tableName = context.getMapperType().getAnnotation(TableName.class);
        if (tableName == null || tableName.value().isBlank()) {
            throw new IllegalStateException("Mapper 未声明表名: " + context.getMapperType().getName());
        }
        return tableName.value();
    }
}
