package com.yule.admin.mapper;

import com.yule.admin.mapper.support.TableMapper;
import com.yule.admin.mapper.support.TableName;
import org.apache.ibatis.annotations.Mapper;

@Mapper
@TableName("sys_role_menu")
public interface SysRoleMenuMapper extends TableMapper {
}
