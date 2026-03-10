package com.yule.admin.mapper;

import com.yule.admin.mapper.support.TableMapper;
import com.yule.admin.mapper.support.TableName;
import org.apache.ibatis.annotations.Mapper;

@Mapper
@TableName("ord_order_log")
public interface OrdOrderLogMapper extends TableMapper {
}
