package com.yule.admin.mapper.support;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.DeleteProvider;
import org.apache.ibatis.annotations.InsertProvider;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.SelectProvider;
import org.apache.ibatis.annotations.UpdateProvider;

public interface TableMapper {

    @SelectProvider(type = TableSqlProvider.class, method = "countAll")
    long countAll();

    @SelectProvider(type = TableSqlProvider.class, method = "selectAll")
    List<Map<String, Object>> selectAll();

    @SelectProvider(type = TableSqlProvider.class, method = "selectById")
    Map<String, Object> selectById(@Param("id") Long id);

    @InsertProvider(type = TableSqlProvider.class, method = "insert")
    @Options(useGeneratedKeys = true, keyProperty = "data.id", keyColumn = "id")
    int insert(@Param("data") Map<String, Object> data);

    @UpdateProvider(type = TableSqlProvider.class, method = "updateById")
    int updateById(@Param("id") Long id, @Param("data") Map<String, Object> data);

    @DeleteProvider(type = TableSqlProvider.class, method = "deleteById")
    int deleteById(@Param("id") Long id);
}
