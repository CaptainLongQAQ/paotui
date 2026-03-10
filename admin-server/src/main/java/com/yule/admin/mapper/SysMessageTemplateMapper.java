package com.yule.admin.mapper;

import com.yule.admin.mapper.support.TableMapper;
import com.yule.admin.mapper.support.TableName;
import org.apache.ibatis.annotations.Mapper;

@Mapper
@TableName("sys_message_template")
public interface SysMessageTemplateMapper extends TableMapper {
}
