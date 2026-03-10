package com.yule.admin.mapper.support;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.stereotype.Component;

@Component
public class TableMapperRegistry {

    private final Map<String, TableMapper> mapperByTable = new LinkedHashMap<>();

    public TableMapperRegistry(ListableBeanFactory beanFactory) {
        for (String beanName : beanFactory.getBeanNamesForAnnotation(Mapper.class)) {
            Class<?> beanType = beanFactory.getType(beanName);
            if (beanType == null) {
                continue;
            }
            String tableName = resolveTableName(beanType);
            if (tableName == null || tableName.isBlank()) {
                continue;
            }
            mapperByTable.put(tableName, beanFactory.getBean(beanName, TableMapper.class));
        }
    }

    public TableMapper getMapper(String table) {
        TableMapper mapper = mapperByTable.get(table);
        if (mapper == null) {
            throw new IllegalArgumentException("未找到表对应的 Mapper: " + table);
        }
        return mapper;
    }

    private String resolveTableName(Class<?> beanType) {
        return Arrays.stream(beanType.getInterfaces())
            .map(this::findTableName)
            .filter(item -> item != null && !item.isBlank())
            .findFirst()
            .orElseGet(() -> findTableName(beanType));
    }

    private String findTableName(Class<?> type) {
        if (type == null) {
            return null;
        }
        TableName tableName = type.getAnnotation(TableName.class);
        if (tableName != null && !tableName.value().isBlank()) {
            return tableName.value();
        }
        return Arrays.stream(type.getInterfaces())
            .map(this::findTableName)
            .filter(item -> item != null && !item.isBlank())
            .findFirst()
            .orElse(null);
    }
}
