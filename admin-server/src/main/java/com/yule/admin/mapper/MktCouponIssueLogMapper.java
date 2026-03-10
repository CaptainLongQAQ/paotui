package com.yule.admin.mapper;

import com.yule.admin.mapper.support.TableMapper;
import com.yule.admin.mapper.support.TableName;
import org.apache.ibatis.annotations.Mapper;

@Mapper
@TableName("mkt_coupon_issue_log")
public interface MktCouponIssueLogMapper extends TableMapper {
}