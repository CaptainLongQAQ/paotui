<template>
  <div class="page-container coupon-page">
    <el-tabs v-model="activeTab" class="coupon-tabs">
      <el-tab-pane label="优惠券模板" name="templates">
        <el-card shadow="never">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" clearable placeholder="名称 / ID" @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.couponType" clearable style="width: 140px">
            <el-option label="满减" value="满减" />
            <el-option label="折扣" value="折扣" />
            <el-option label="免运费" value="免运费" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable style="width: 140px">
            <el-option label="进行中" value="ENABLED" />
            <el-option label="已停用" value="DISABLED" />
            <el-option label="已过期" value="EXPIRED" />
            <el-option label="已删除" value="DELETED" />
          </el-select>
        </el-form-item>
        <el-form-item label="有效期">
          <el-date-picker
            v-model="query.validRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
          />
        </el-form-item>
        <el-form-item>
          <el-space>
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button type="info" @click="handleReset">重置</el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <div class="toolbar-row">
        <el-space wrap>
          <el-button type="success" class="toolbar-btn" @click="openEdit()">新增优惠券</el-button>
          <el-button :disabled="!selectedRows.length" type="danger" class="toolbar-btn" @click="handleBatchDelete('logical')">批量逻辑删除</el-button>
          <el-button :disabled="!selectedRows.length" type="danger" class="toolbar-btn" @click="handleBatchDelete('physical')">批量物理删除</el-button>
          <el-button type="warning" class="toolbar-btn" @click="handleExport">导出 CSV</el-button>
          <el-button type="info" class="toolbar-btn" @click="loadData">刷新</el-button>
        </el-space>
        <el-popover placement="bottom-end" :width="220" trigger="click">
          <template #reference>
            <el-button type="info" class="toolbar-btn">列设置</el-button>
          </template>
          <el-checkbox-group v-model="visibleColumnKeys" class="column-panel">
            <el-checkbox v-for="column in allColumns" :key="column.key" :value="column.key">{{ column.label }}</el-checkbox>
          </el-checkbox-group>
        </el-popover>
      </div>

      <el-table v-loading="loading" :data="tableData" border @selection-change="handleSelectionChange" @sort-change="handleSortChange">
        <el-table-column type="selection" width="48" fixed="left" />
        <el-table-column v-if="columnVisible('id')" prop="id" label="ID" width="80" sortable="custom" />
        <el-table-column v-if="columnVisible('couponName')" prop="couponName" label="优惠券名称" min-width="180" sortable="custom" />
        <el-table-column v-if="columnVisible('couponType')" prop="couponType" label="类型" min-width="110">
          <template #default="scope">
            <el-tag :type="typeTagMap[scope.row.couponType] || 'info'">{{ scope.row.couponType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="columnVisible('faceValue')" label="面额/规则" min-width="160">
          <template #default="scope">{{ formatFaceValue(scope.row) }}</template>
        </el-table-column>
        <el-table-column v-if="columnVisible('thresholdAmount')" prop="thresholdAmount" label="使用门槛" min-width="110" sortable="custom">
          <template #default="scope">{{ formatCurrency(scope.row.thresholdAmount) }}</template>
        </el-table-column>
        <el-table-column v-if="columnVisible('totalCount')" prop="totalCount" label="总量" min-width="90" sortable="custom" />
        <el-table-column v-if="columnVisible('stockCount')" prop="stockCount" label="实时库存" min-width="100" sortable="custom" />
        <el-table-column v-if="columnVisible('receivedCount')" prop="receivedCount" label="已发放" min-width="100" sortable="custom" />
        <el-table-column v-if="columnVisible('usedCount')" prop="usedCount" label="已使用" min-width="100" sortable="custom" />
        <el-table-column v-if="columnVisible('statusText')" prop="statusText" label="\u72b6\u6001" min-width="110">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.statusCode)">{{ scope.row.statusText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="columnVisible('validity')" label="有效期" min-width="220">
          <template #default="scope">{{ formatValidity(scope.row) }}</template>
        </el-table-column>
        <el-table-column v-if="columnVisible('perUserLimit')" prop="perUserLimit" label="每人限领" min-width="100" />
        <el-table-column label="操作" fixed="right" width="300">
          <template #default="scope">
            <el-space wrap>
              <el-button link type="primary" @click="showDetail(scope.row.id)">详情</el-button>
              <el-button link type="primary" @click="openEdit(scope.row)">编辑</el-button>
              <el-button link type="success" @click="openIssue(scope.row)">发放</el-button>
              <el-button link type="danger" @click="handleDelete(scope.row, 'logical')">逻辑删除</el-button>
              <el-button link type="danger" @click="handleDelete(scope.row, 'physical')">物理删除</el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          background
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="loadData"
          @size-change="handleSearch"
        />
      </div>
    </el-card>
      </el-tab-pane>
      
      <el-tab-pane label="用户优惠券" name="userCoupons">
        <el-card shadow="never">
          <el-form :inline="true" :model="userCouponQuery" class="filter-form">
            <el-form-item label="用户/券名">
              <el-input
                v-model="userCouponQuery.keyword"
                clearable
                placeholder="用户ID / 昵称 / 手机号 / 券名称"
                @keyup.enter="handleUserCouponSearch"
              />
            </el-form-item>
            <el-form-item label="优惠券名称">
              <el-select v-model="userCouponQuery.couponType" clearable style="width: 140px">
                <el-option label="满减" value="满减" />
                <el-option label="满减" value="满减" />
                <el-option label="免运费" value="免运费" />
              </el-select>
            </el-form-item>
            <el-form-item label="使用状态">
              <el-select v-model="userCouponQuery.status" clearable style="width: 140px">
                <el-option label="未使用" :value="0" />
                <el-option label="已使用" :value="1" />
                <el-option label="已过期" :value="2" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-space>
                <el-button type="primary" @click="handleUserCouponSearch">查询</el-button>
                <el-button type="info" @click="handleUserCouponReset">重置</el-button>
                <el-button type="success" @click="handleUserCouponExport">导出 CSV</el-button>
              </el-space>
            </el-form-item>
          </el-form>

          <el-table v-loading="userCouponLoading" :data="userCouponTableData" border>
            <el-table-column prop="userId" label="用户ID" min-width="100" />
            <el-table-column prop="userNickname" label="使用状态" min-width="140" />
            <el-table-column prop="userPhone" label="手机号" min-width="140" />
            <el-table-column prop="couponName" label="优惠券名称" min-width="180" />
            <el-table-column prop="couponType" label="类型" min-width="110">
              <template #default="scope">
                <el-tag :type="typeTagMap[scope.row.couponType] || 'info'">{{ scope.row.couponType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="面额" min-width="150">
              <template #default="scope">{{ formatFaceValue(scope.row) }}</template>
            </el-table-column>
            <el-table-column prop="validPeriod" label="有效期" min-width="280" />
            <el-table-column prop="statusText" label="使用状态" min-width="110">
              <template #default="scope">
                <el-tag :type="userCouponStatusTagType(scope.row.status)">{{ scope.row.statusText }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="couponCode" label="券码" min-width="180" />
            <el-table-column prop="orderNo" label="使用状态" min-width="160" />
          </el-table>

          <div class="pager">
            <el-pagination
              v-model:current-page="userCouponQuery.pageNum"
              v-model:page-size="userCouponQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :total="userCouponTotal"
              background
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="loadUserCouponData"
              @size-change="handleUserCouponSearch"
            />
          </div>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="积分抽奖" name="lottery">
        <el-card shadow="never">
          <el-form :inline="true" :model="lotteryQuery" class="filter-form">
            <el-form-item label="关键词">
              <el-input v-model="lotteryQuery.keyword" clearable placeholder="活动名称 / 编码" @keyup.enter="handleLotterySearch" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="lotteryQuery.status" clearable style="width: 140px">
                <el-option label="启用" :value="1" />
                <el-option label="停用" :value="0" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-space>
                <el-button type="primary" @click="handleLotterySearch">查询</el-button>
                <el-button type="info" @click="handleLotteryReset">重置</el-button>
              </el-space>
            </el-form-item>
          </el-form>

          <div class="toolbar-row">
            <el-space wrap>
              <el-button type="success" class="toolbar-btn" @click="openLotteryEdit()">新增活动</el-button>
              <el-button type="info" class="toolbar-btn" @click="loadLotteryActivities">刷新</el-button>
            </el-space>
          </div>

          <el-table v-loading="lotteryLoading" :data="lotteryActivities" border>
            <el-table-column prop="activityCode" label="活动编码" min-width="140" />
            <el-table-column prop="activityName" label="活动名称" min-width="180" />
            <el-table-column prop="schoolName" label="学校" min-width="120" />
            <el-table-column prop="campusName" label="校区" min-width="120" />
            <el-table-column prop="costPoints" label="单次消耗积分" min-width="120" />
            <el-table-column prop="dailyLimitPerUser" label="每日上限" min-width="100" />
            <el-table-column prop="totalLimitPerUser" label="总上限" min-width="100" />
            <el-table-column prop="remainStock" label="剩余库存" min-width="100" />
            <el-table-column prop="status" label="状态" min-width="90">
              <template #default="scope">
                <el-tag :type="scope.row.status === 1 ? 'success' : 'info'">{{ scope.row.status === 1 ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="startTime" label="开始时间" min-width="170" />
            <el-table-column prop="endTime" label="结束时间" min-width="170" />
            <el-table-column label="操作" min-width="280" fixed="right">
              <template #default="scope">
                <el-space wrap>
                  <el-button link type="primary" @click="openPrizeDialog(scope.row)">奖品池</el-button>
                  <el-button link type="primary" @click="openLotteryEdit(scope.row)">编辑</el-button>
                  <el-button link type="danger" @click="handleDeleteLottery(scope.row)">删除</el-button>
                </el-space>
              </template>
            </el-table-column>
          </el-table>

          <el-divider />

          <el-form :inline="true" :model="drawQuery" class="filter-form">
            <el-form-item label="活动">
              <el-select v-model="drawQuery.activityId" clearable filterable style="width: 220px" placeholder="请选择活动">
                <el-option
                  v-for="item in lotteryActivities"
                  :key="item.id"
                  :label="item.activityName"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="用户ID">
              <el-input v-model="drawQuery.userId" clearable placeholder="用户ID" />
            </el-form-item>
            <el-form-item>
              <el-space>
                <el-button type="primary" @click="loadDrawRecords">查询抽奖记录</el-button>
                <el-button type="info" @click="loadPointLedgers">查询积分流水</el-button>
              </el-space>
            </el-form-item>
          </el-form>

          <el-row :gutter="16">
            <el-col :span="12">
              <el-card shadow="never">
                <template #header>抽奖记录</template>
                <el-table v-loading="drawLoading" :data="drawRecords" border height="320">
                  <el-table-column prop="drawNo" label="抽奖单号" min-width="150" />
                  <el-table-column prop="activityName" label="活动" min-width="120" />
                  <el-table-column prop="userNickname" label="用户" min-width="110" />
                  <el-table-column prop="costPoints" label="消耗积分" min-width="90" />
                  <el-table-column prop="prizeName" label="抽奖结果" min-width="130" />
                  <el-table-column prop="createdTime" label="时间" min-width="150" />
                </el-table>
              </el-card>
            </el-col>
            <el-col :span="12">
              <el-card shadow="never">
                <template #header>积分流水</template>
                <el-table v-loading="pointLoading" :data="pointLedgers" border height="320">
                  <el-table-column prop="userNickname" label="用户" min-width="110" />
                  <el-table-column prop="changeType" label="类型" min-width="90" />
                  <el-table-column prop="bizType" label="业务" min-width="110" />
                  <el-table-column prop="pointsDelta" label="变动" min-width="90" />
                  <el-table-column prop="balanceAfter" label="变动后" min-width="90" />
                  <el-table-column prop="createdTime" label="时间" min-width="150" />
                </el-table>
              </el-card>
            </el-col>
          </el-row>

          <el-divider />

          <el-row :gutter="16">
            <el-col :span="12">
              <el-card shadow="never">
                <template #header>积分规则配置</template>
                <el-form :model="pointRuleForm" label-width="130px">
                  <el-form-item label="订单完成奖励">
                    <el-input-number v-model="pointRuleForm.orderFinishPoints" :min="0" />
                  </el-form-item>
                  <el-form-item label="订单支付奖励">
                    <el-input-number v-model="pointRuleForm.orderPayPoints" :min="0" />
                  </el-form-item>
                  <el-form-item label="每日登录奖励">
                    <el-input-number v-model="pointRuleForm.dailySignPoints" :min="0" />
                  </el-form-item>
                  <el-form-item>
                    <el-button type="success" @click="handleSavePointRules">保存规则</el-button>
                  </el-form-item>
                </el-form>
              </el-card>
            </el-col>
            <el-col :span="12">
              <el-card shadow="never">
                <template #header>手工调分</template>
                <el-form :model="manualPointForm" label-width="120px">
                  <el-form-item label="用户">
                    <el-space style="width: 100%">
                      <el-input v-model="manualPointForm.userLabel" readonly placeholder="请选择用户" style="width: 320px" />
                      <el-button type="primary" @click="openUserSelect">选择用户</el-button>
                    </el-space>
                  </el-form-item>
                  <el-form-item label="调整积分">
                    <el-input-number v-model="manualPointForm.pointsDelta" />
                  </el-form-item>
                  <el-form-item label="备注">
                    <el-input v-model="manualPointForm.remark" placeholder="例如：运营补偿" />
                  </el-form-item>
                  <el-form-item>
                    <el-button type="warning" @click="handleManualAdjust">确认调分</el-button>
                  </el-form-item>
                </el-form>
              </el-card>
            </el-col>
          </el-row>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <el-drawer v-model="drawerVisible" title="优惠券详情" size="980px">
      <template v-if="detail">
        <div class="stats-grid">
          <div class="stat-card"><div class="stat-label">发放总量</div><div class="stat-value">{{ detail.statistics?.totalCount || 0 }}</div></div>
          <div class="stat-card"><div class="stat-label">实时库存</div><div class="stat-value">{{ detail.statistics?.stockCount || 0 }}</div></div>
          <div class="stat-card"><div class="stat-label">领取数量</div><div class="stat-value">{{ detail.statistics?.receivedCount || 0 }}</div></div>
          <div class="stat-card"><div class="stat-label">使用数量</div><div class="stat-value">{{ detail.statistics?.usedCount || 0 }}</div></div>
        </div>

        <el-descriptions :column="2" border class="drawer-block">
          <el-descriptions-item label="优惠券名称">{{ detail.couponName }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ detail.couponType }}</el-descriptions-item>
          <el-descriptions-item label="面额/规则">{{ formatFaceValue(detail) }}</el-descriptions-item>
          <el-descriptions-item label="每人限领">{{ detail.perUserLimit }}</el-descriptions-item>
          <el-descriptions-item label="适用范围">{{ formatRange(detail) }}</el-descriptions-item>
          <el-descriptions-item label="服务范围">{{ (detail.serviceScopes || []).join('、') || '全部服务' }}</el-descriptions-item>
          <el-descriptions-item label="有效期">{{ formatValidity(detail) }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ detail.statusText }}</el-descriptions-item>
          <el-descriptions-item label="说明" :span="2">{{ detail.couponDesc || '-' }}</el-descriptions-item>
        </el-descriptions>

        <el-tabs class="drawer-block">
          <el-tab-pane label="领取统计">
            <el-table :data="detail.recentCoupons || []" border>
              <el-table-column prop="nickname" label="用户昵称" min-width="140" />
              <el-table-column prop="phone" label="手机号" min-width="140" />
              <el-table-column prop="couponCode" label="券码" min-width="180" />
              <el-table-column prop="statusText" label="状态" min-width="100" />
              <el-table-column prop="receiveTime" label="领取时间" min-width="180" />
              <el-table-column prop="orderNo" label="关联订单" min-width="150" />
            </el-table>
          </el-tab-pane>
          <el-tab-pane label="关联订单">
            <el-table :data="detail.relatedOrders || []" border>
              <el-table-column prop="orderNo" label="订单号" min-width="180" />
              <el-table-column prop="serviceName" label="业务类型" min-width="120" />
              <el-table-column prop="userPhone" label="用户手机号" min-width="140" />
              <el-table-column prop="orderStatus" label="订单状态" min-width="120" />
              <el-table-column prop="payAmount" label="订单金额" min-width="110">
                <template #default="scope">{{ formatCurrency(scope.row.payAmount) }}</template>
              </el-table-column>
            </el-table>
          </el-tab-pane>
          <el-tab-pane label="发放日志">
            <el-table :data="detail.issueLogs || []" border>
              <el-table-column prop="batchNo" label="批次号" min-width="180" />
              <el-table-column prop="issueModeLabel" label="发放方式" min-width="120" />
              <el-table-column prop="targetCount" label="目标数" min-width="90" />
              <el-table-column prop="successCount" label="成功数" min-width="90" />
              <el-table-column prop="failCount" label="失败数" min-width="90" />
              <el-table-column label="进度" min-width="160">
                <template #default="scope"><el-progress :percentage="scope.row.progressPercent || 0" :stroke-width="10" /></template>
              </el-table-column>
              <el-table-column prop="taskStatus" label="任务状态" min-width="120" />
              <el-table-column prop="createdTime" label="创建时间" min-width="180" />
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </template>
    </el-drawer>

    <el-dialog v-model="editVisible" :title="editForm.id ? '编辑优惠券' : '新增优惠券'" width="760px" destroy-on-close>
      <el-steps :active="editStep" finish-status="success" simple class="steps-bar">
        <el-step title="基础信息" />
        <el-step title="库存有效期" />
        <el-step title="适用范围" />
      </el-steps>

      <el-form :model="editForm" label-width="110px" class="edit-form">
        <template v-if="editStep === 0">
          <el-form-item label="优惠券名称" required>
            <el-input v-model="editForm.couponName" maxlength="100" show-word-limit @blur="handleNameBlur" />
          </el-form-item>
          <el-form-item label="优惠券类型" required>
            <el-radio-group v-model="editForm.couponType">
              <el-radio-button label="满减" value="满减" />
              <el-radio-button label="折扣" value="折扣" />
              <el-radio-button label="免运费" value="免运费" />
            </el-radio-group>
          </el-form-item>
          <el-form-item label="使用门槛" required>
            <el-input-number v-model="editForm.thresholdAmount" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
          <el-form-item v-if="editForm.couponType !== '折扣'" label="优惠面额" required>
            <el-input-number v-model="editForm.discountAmount" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
          <el-form-item v-else label="折扣值（折）" required>
            <el-input-number v-model="editForm.discountRate" :min="0.1" :max="10" :precision="1" style="width: 100%" />
          </el-form-item>
          <el-form-item v-if="editForm.couponType === '折扣'" label="最高优惠金额">
            <el-input-number v-model="editForm.maxDiscountAmount" :min="0" :precision="2" style="width: 100%" />
          </el-form-item>
          <el-form-item label="优惠说明">
            <el-input v-model="editForm.couponDesc" type="textarea" :rows="3" maxlength="255" show-word-limit />
          </el-form-item>
        </template>

        <template v-else-if="editStep === 1">
          <el-form-item label="发放总量" required>
            <el-input-number v-model="editForm.totalCount" :min="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="每人限领" required>
            <el-input-number v-model="editForm.perUserLimit" :min="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="有效期类型" required>
            <el-radio-group v-model="editForm.validType">
              <el-radio-button label="固定时间" value="固定时间" />
              <el-radio-button label="领券后天数" value="领券后天数" />
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="editForm.validType === '固定时间'" label="有效期" required>
            <el-date-picker v-model="editForm.validRange" type="datetimerange" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
          </el-form-item>
          <el-form-item v-else label="领券后有效天数" required>
            <el-input-number v-model="editForm.validDays" :min="1" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="editForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
          </el-form-item>
        </template>

        <template v-else>
          <el-form-item label="服务范围">
            <el-select v-model="editForm.serviceScopes" multiple collapse-tags collapse-tags-tooltip style="width: 100%">
              <el-option v-for="item in serviceScopeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="适用范围类型">
            <el-radio-group v-model="editForm.applicableRangeType">
              <el-radio-button label="全部业务" value="ALL" />
              <el-radio-button label="指定服务" value="SERVICE" />
              <el-radio-button label="指定商品" value="GOODS" />
            </el-radio-group>
          </el-form-item>
          <el-form-item label="适用范围明细">
            <el-select v-model="editForm.applicableRanges" multiple allow-create filterable default-first-option style="width: 100%" placeholder="可直接输入多个服务编码或商品标识" />
          </el-form-item>
        </template>
      </el-form>

      <template #footer>
        <el-button type="info" @click="editVisible = false">取消</el-button>
        <el-button v-if="editStep > 0" type="info" @click="editStep -= 1">上一步</el-button>
        <el-button v-if="editStep < 2" type="primary" @click="handleEditNext">下一步</el-button>
        <el-button v-else type="success" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="issueVisible" title="发放优惠券" width="860px" destroy-on-close>
      <div class="issue-layout">
        <el-form :model="issueForm" label-width="110px" class="issue-form">
          <el-form-item label="发放方式" required>
            <el-radio-group v-model="issueForm.issueMode" @change="handleIssueModeChange">
              <el-radio-button label="全部用户" value="ALL_USERS" />
              <el-radio-button label="会员等级" value="MEMBER_LEVEL" />
              <el-radio-button label="注册时间" value="REGISTER_TIME" />
              <el-radio-button label="消费频次" value="CONSUME_FREQUENCY" />
              <el-radio-button label="指定用户" value="DESIGNATED_USERS" />
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="issueForm.issueMode === 'MEMBER_LEVEL'" label="会员等级">
            <el-select v-model="issueForm.memberLevels" multiple style="width: 100%">
              <el-option label="新客" value="NEW" />
              <el-option label="银卡" value="SILVER" />
              <el-option label="金卡" value="GOLD" />
              <el-option label="铂金" value="PLATINUM" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="issueForm.issueMode === 'REGISTER_TIME'" label="注册时间">
            <el-date-picker v-model="issueForm.registerRange" type="daterange" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
          <template v-if="issueForm.issueMode === 'CONSUME_FREQUENCY'">
            <el-form-item label="最少下单次数"><el-input-number v-model="issueForm.minOrderCount" :min="0" style="width: 100%" /></el-form-item>
            <el-form-item label="最多下单次数"><el-input-number v-model="issueForm.maxOrderCount" :min="0" style="width: 100%" /></el-form-item>
          </template>
          <template v-if="issueForm.issueMode === 'DESIGNATED_USERS'">
            <el-form-item label="用户搜索">
              <el-input v-model="issueForm.keyword" placeholder="输入用户ID / 学号 / 昵称 / 手机号" clearable>
                <template #append><el-button type="primary" @click="searchUsers">搜索</el-button></template>
              </el-input>
            </el-form-item>
            <el-form-item label="批量导入">
              <el-upload :auto-upload="false" accept=".csv,.txt" :show-file-list="false" :on-change="handleImportFileChange">
                <el-button type="warning">导入 CSV/TXT</el-button>
              </el-upload>
            </el-form-item>
            <el-form-item label="手动输入">
              <el-input v-model="issueForm.identifierText" type="textarea" :rows="3" placeholder="支持粘贴 Excel/CSV 单列内容，按换行或逗号分隔" />
            </el-form-item>
            <el-table :data="issueUserOptions" border max-height="220" @selection-change="handleIssueUserSelection">
              <el-table-column type="selection" width="48" />
              <el-table-column prop="id" label="用户ID" width="90" />
              <el-table-column prop="nickname" label="昵称" min-width="120" />
              <el-table-column prop="phone" label="手机号" min-width="140" />
              <el-table-column prop="memberLevel" label="会员等级" min-width="100" />
              <el-table-column prop="orderCount" label="订单数" min-width="90" />
            </el-table>
          </template>
          <el-form-item label="通知方式">
            <el-checkbox-group v-model="issueForm.notifyChannels">
              <el-checkbox value="站内信">站内信</el-checkbox>
              <el-checkbox value="短信">短信（模拟）</el-checkbox>
              <el-checkbox value="Push">Push（模拟）</el-checkbox>
            </el-checkbox-group>
          </el-form-item>
        </el-form>

        <div class="issue-preview">
          <div class="preview-card">
            <div class="preview-title">库存预览</div>
            <div class="preview-row"><span>当前库存</span><strong>{{ currentTemplate?.stockCount ?? 0 }}</strong></div>
            <div class="preview-row"><span>目标用户数</span><strong>{{ issuePreview.targetCount || 0 }}</strong></div>
            <div class="preview-row"><span>预计扣减</span><strong>{{ issuePreview.estimatedDeductStock || 0 }}</strong></div>
            <div class="preview-row"><span>预计剩余</span><strong>{{ issuePreview.estimatedRemainingStock ?? (currentTemplate?.stockCount ?? 0) }}</strong></div>
            <div class="preview-warn" v-if="(issuePreview.warnings || []).length">
              <div v-for="item in issuePreview.warnings" :key="item">{{ item }}</div>
            </div>
          </div>
          <div class="preview-card">
            <div class="preview-title">任务进度</div>
            <div v-if="latestIssueLog">
              <div class="preview-row"><span>批次号</span><strong>{{ latestIssueLog.batchNo }}</strong></div>
              <div class="preview-row"><span>状态</span><strong>{{ latestIssueLog.taskStatus }}</strong></div>
              <el-button v-if="latestIssueLog.failCount" text type="warning" @click="handleRetryIssue">失败重试</el-button>
              <el-progress :percentage="latestIssueLog.progressPercent || 0" :stroke-width="12" />
            </div>
            <div v-else class="preview-empty">点击“预览目标用户”后可继续发放</div>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button type="info" @click="issueVisible = false">取消</el-button>
        <el-button type="warning" @click="handlePreviewIssue">预览目标用户</el-button>
        <el-button type="success" @click="submitIssue">确认发放</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="lotteryEditVisible" :title="lotteryEditForm.id ? '编辑抽奖活动' : '新增抽奖活动'" width="680px" destroy-on-close>
      <el-form :model="lotteryEditForm" label-width="120px">
        <el-form-item label="活动编码">
          <el-input v-model="lotteryEditForm.activityCode" placeholder="可不填，后端自动生成" />
        </el-form-item>
        <el-form-item label="活动名称" required>
          <el-input v-model="lotteryEditForm.activityName" />
        </el-form-item>
        <el-form-item label="学校" required>
          <el-select
            v-model="lotteryEditForm.schoolId"
            clearable
            filterable
            style="width: 100%"
            placeholder="请选择学校"
            @change="handleLotterySchoolChange"
          >
            <el-option
              v-for="item in schoolOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="校区">
          <el-select
            v-model="lotteryEditForm.campusId"
            clearable
            filterable
            style="width: 100%"
            placeholder="请选择校区（不选表示全校区）"
          >
            <el-option
              v-for="item in filteredCampusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="单次消耗积分">
          <el-input-number v-model="lotteryEditForm.costPoints" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="每日次数上限">
          <el-input-number v-model="lotteryEditForm.dailyLimitPerUser" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="总次数上限">
          <el-input-number v-model="lotteryEditForm.totalLimitPerUser" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="lotteryEditForm.startTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="lotteryEditForm.endTime"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="lotteryEditForm.status" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="lotteryEditVisible = false">取消</el-button>
        <el-button type="primary" @click="submitLotteryEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="prizeDialogVisible" :title="`奖品池 - ${currentLotteryActivity?.activityName || ''}`" width="860px" destroy-on-close>
      <div class="toolbar-row">
        <el-space>
          <el-button type="success" @click="openPrizeEdit()">新增奖品</el-button>
          <el-button type="info" @click="loadLotteryPrizes">刷新</el-button>
        </el-space>
      </div>
      <el-table v-loading="prizeLoading" :data="lotteryPrizes" border>
        <el-table-column prop="prizeName" label="奖品名称" min-width="150" />
        <el-table-column prop="prizeType" label="奖品类型" min-width="100" />
        <el-table-column prop="prizeValue" label="奖品值" min-width="100" />
        <el-table-column prop="weight" label="权重" min-width="90" />
        <el-table-column prop="totalStock" label="总库存" min-width="90" />
        <el-table-column prop="remainStock" label="剩余库存" min-width="90" />
        <el-table-column prop="couponTemplateName" label="优惠券模板" min-width="150" />
        <el-table-column label="操作" min-width="180" fixed="right">
          <template #default="scope">
            <el-space>
              <el-button link type="primary" @click="openPrizeEdit(scope.row)">编辑</el-button>
              <el-button link type="danger" @click="handleDeletePrize(scope.row)">删除</el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <el-dialog v-model="prizeEditVisible" :title="prizeEditForm.id ? '编辑奖品' : '新增奖品'" width="600px" destroy-on-close>
      <el-form :model="prizeEditForm" label-width="110px">
        <el-form-item label="奖品名称" required>
          <el-input v-model="prizeEditForm.prizeName" />
        </el-form-item>
        <el-form-item label="奖品类型" required>
          <el-select v-model="prizeEditForm.prizeType" style="width: 100%">
            <el-option label="谢谢参与" value="NONE" />
            <el-option label="积分奖励" value="POINTS" />
            <el-option label="优惠券" value="COUPON" />
          </el-select>
        </el-form-item>
        <el-form-item label="奖品值">
          <el-input-number v-model="prizeEditForm.prizeValue" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="优惠券模板" v-if="prizeEditForm.prizeType === 'COUPON'">
          <el-select v-model="prizeEditForm.couponTemplateId" clearable filterable style="width: 100%" placeholder="请选择优惠券模板">
            <el-option
              v-for="item in couponTemplateOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="权重">
          <el-input-number v-model="prizeEditForm.weight" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="总库存">
          <el-input-number v-model="prizeEditForm.totalStock" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="剩余库存">
          <el-input-number v-model="prizeEditForm.remainStock" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="prizeEditForm.sortNo" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="prizeEditForm.status" style="width: 100%">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="prizeEditVisible = false">取消</el-button>
        <el-button type="primary" @click="submitPrizeEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="userSelectVisible" title="选择用户" width="900px" destroy-on-close>
      <el-form :inline="true" :model="userSelectQuery" class="filter-form">
        <el-form-item label="关键词">
          <el-input
            v-model="userSelectQuery.keyword"
            clearable
            placeholder="用户ID / 昵称 / 手机号 / 用户编号"
            @keyup.enter="handleUserSelectSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="userSelectQuery.status" clearable style="width: 140px">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-space>
            <el-button type="primary" @click="handleUserSelectSearch">查询</el-button>
            <el-button type="info" @click="handleUserSelectReset">重置</el-button>
          </el-space>
        </el-form-item>
      </el-form>

      <el-table v-loading="userSelectLoading" :data="userSelectTableData" border>
        <el-table-column prop="id" label="用户ID" width="90" />
        <el-table-column prop="userNo" label="用户编号" min-width="140" />
        <el-table-column prop="nickname" label="昵称" min-width="140" />
        <el-table-column prop="phone" label="手机号" min-width="140" />
        <el-table-column prop="schoolName" label="学校" min-width="120" />
        <el-table-column prop="campusName" label="校区" min-width="120" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="scope">
            <el-tag :type="Number(scope.row.status) === 1 ? 'success' : 'danger'">
              {{ Number(scope.row.status) === 1 ? "正常" : "禁用" }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="chooseAdjustUser(scope.row)">选择</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="userSelectQuery.pageNum"
          v-model:page-size="userSelectQuery.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="userSelectTotal"
          background
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="loadUserSelectData"
          @size-change="handleUserSelectSearch"
        />
      </div>

      <template #footer>
        <el-button @click="userSelectVisible = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>
<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from "vue"
import { ElMessage, ElMessageBox } from "element-plus"
import {
  batchDeleteCouponTemplates,
  checkCouponTemplateName,
  createCouponTemplate,
  createLotteryActivity,
  createLotteryPrize,
  deleteCouponTemplate,
  deleteLotteryActivity,
  deleteLotteryPrize,
  exportCouponTemplates,
  exportUserCoupons,
  getLotteryActivities,
  getLotteryDrawRecords,
  getLotteryPrizes,
  getPointLedgerPage,
  getPointRules,
  getSchools,
  getCampuses,
  getCouponIssueLogs,
  getUserCouponPage,
  getUserPage,
  getCouponTemplateDetail,
  getCouponTemplates,
  issueCouponTemplate,
  manualAdjustPoints,
  previewCouponIssue,
  retryCouponIssue,
  searchCouponUsers,
  updateCouponTemplate,
  updateLotteryActivity,
  updateLotteryPrize,
  updatePointRules,
} from "@/api/admin"
import { cloneData, exportCsv, getPageData } from "@/utils/admin"

const activeTab = ref("templates")
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const selectedRows = ref([])
const drawerVisible = ref(false)
const detail = ref(null)
const editVisible = ref(false)
const editStep = ref(0)
const issueVisible = ref(false)
const issueUserOptions = ref([])
const issuePreview = reactive({})
const latestIssueLog = ref(null)
const currentTemplate = ref(null)
const issuePollingTimer = ref(null)
const userCouponLoading = ref(false)
const userCouponTableData = ref([])
const userCouponTotal = ref(0)
const lotteryLoading = ref(false)
const lotteryActivities = ref([])
const drawLoading = ref(false)
const drawRecords = ref([])
const pointLoading = ref(false)
const pointLedgers = ref([])
const schoolOptions = ref([])
const campusOptions = ref([])
const couponTemplateOptions = ref([])
const prizeDialogVisible = ref(false)
const prizeLoading = ref(false)
const currentLotteryActivity = ref(null)
const lotteryPrizes = ref([])
const lotteryEditVisible = ref(false)
const lotteryEditForm = reactive(createDefaultLotteryEditForm())
const prizeEditVisible = ref(false)
const prizeEditForm = reactive(createDefaultPrizeEditForm())
const pointRuleForm = reactive({
  orderFinishPoints: 10,
  orderPayPoints: 0,
  dailySignPoints: 0,
})
const manualPointForm = reactive({
  userId: undefined,
  userLabel: "",
  pointsDelta: 0,
  remark: "",
})
const userSelectVisible = ref(false)
const userSelectLoading = ref(false)
const userSelectTableData = ref([])
const userSelectTotal = ref(0)
const userSelectQuery = reactive({
  keyword: "",
  status: undefined,
  pageNum: 1,
  pageSize: 10,
})

const filteredCampusOptions = computed(() => {
  const selectedSchoolId = Number(lotteryEditForm.schoolId || 0)
  if (!selectedSchoolId) return campusOptions.value
  return campusOptions.value.filter((item) => Number(item.schoolId) === selectedSchoolId)
})

const query = reactive({
  keyword: "",
  couponType: "",
  status: "",
  validRange: [],
  sortProp: "createdTime",
  sortOrder: "descending",
  pageNum: 1,
  pageSize: 10,
})

const userCouponQuery = reactive({
  keyword: "",
  couponType: "",
  status: undefined,
  pageNum: 1,
  pageSize: 10,
})

const lotteryQuery = reactive({
  keyword: "",
  status: undefined,
})

const drawQuery = reactive({
  activityId: "",
  userId: "",
})

const editForm = reactive(createDefaultEditForm())
const issueForm = reactive(createDefaultIssueForm())

const serviceScopeOptions = [
  { label: "快递代取", value: "EXPRESS" },
  { label: "外卖代取", value: "TAKEOUT" },
  { label: "代买代送", value: "PURCHASE" },
  { label: "帮办帮排", value: "QUEUE" },
  { label: "其他订单", value: "OTHER" },
]

const typeTagMap = {
  满减: "success",
  折扣: "warning",
  免运费: "info",
}

const allColumns = [
  { key: "id", label: "ID" },
  { key: "couponName", label: "优惠券名称" },
  { key: "couponType", label: "类型" },
  { key: "faceValue", label: "面额/规则" },
  { key: "thresholdAmount", label: "使用门槛" },
  { key: "totalCount", label: "总量" },
  { key: "stockCount", label: "实时库存" },
  { key: "receivedCount", label: "已发放" },
  { key: "usedCount", label: "已使用" },
  { key: "statusText", label: "状态" },
  { key: "validity", label: "有效期" },
  { key: "perUserLimit", label: "每人限领" },
]
const visibleColumnKeys = ref(allColumns.map((item) => item.key))

function columnVisible(key) {
  return visibleColumnKeys.value.includes(key)
}

function createDefaultEditForm() {
  return {
    id: undefined,
    couponName: "",
    couponType: "满减",
    couponDesc: "",
    thresholdAmount: 0,
    discountAmount: 0,
    discountRate: 9,
    maxDiscountAmount: undefined,
    totalCount: 100,
    perUserLimit: 1,
    validType: "固定时间",
    validRange: [],
    validDays: 7,
    serviceScopes: ["EXPRESS"],
    applicableRangeType: "ALL",
    applicableRanges: [],
    status: 1,
  }
}

function createDefaultIssueForm() {
  return {
    issueMode: "ALL_USERS",
    memberLevels: [],
    registerRange: [],
    minOrderCount: 0,
    maxOrderCount: undefined,
    keyword: "",
    identifierText: "",
    userIds: [],
    notifyChannels: ["站内信"],
  }
}

function createDefaultLotteryEditForm() {
  return {
    id: undefined,
    activityCode: "",
    activityName: "",
    schoolId: undefined,
    campusId: undefined,
    costPoints: 10,
    dailyLimitPerUser: 20,
    totalLimitPerUser: 0,
    status: 1,
    startTime: "",
    endTime: "",
    ruleJson: "",
  }
}

function createDefaultPrizeEditForm() {
  return {
    id: undefined,
    activityId: undefined,
    prizeName: "",
    prizeType: "NONE",
    prizeValue: 0,
    couponTemplateId: undefined,
    weight: 1,
    totalStock: 0,
    remainStock: 0,
    status: 1,
    sortNo: 0,
  }
}

function getQueryParams() {
  return {
    keyword: query.keyword || undefined,
    couponType: query.couponType || undefined,
    status: query.status || undefined,
    validStart: query.validRange?.[0],
    validEnd: query.validRange?.[1],
    sortProp: query.sortProp,
    sortOrder: query.sortOrder,
    pageNum: query.pageNum,
    pageSize: query.pageSize,
  }
}

async function loadData() {
  loading.value = true
  try {
    const response = await getCouponTemplates(getQueryParams())
    const page = getPageData(response)
    tableData.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}


async function loadUserCouponData() {
  userCouponLoading.value = true
  try {
    const response = await getUserCouponPage({
      keyword: userCouponQuery.keyword || undefined,
      couponType: userCouponQuery.couponType || undefined,
      status: userCouponQuery.status,
      pageNum: userCouponQuery.pageNum,
      pageSize: userCouponQuery.pageSize,
    })
    const page = getPageData(response)
    userCouponTableData.value = page.records
    userCouponTotal.value = page.total
  } finally {
    userCouponLoading.value = false
  }
}

function handleUserCouponSearch() {
  userCouponQuery.pageNum = 1
  loadUserCouponData()
}

function handleUserCouponReset() {
  Object.assign(userCouponQuery, {
    keyword: "",
    couponType: "",
    status: undefined,
    pageNum: 1,
    pageSize: 10,
  })
  loadUserCouponData()
}

async function handleUserCouponExport() {
  const response = await exportUserCoupons({
    keyword: userCouponQuery.keyword || undefined,
    couponType: userCouponQuery.couponType || undefined,
    status: userCouponQuery.status,
  })
  const rows = (response.data || []).map((item) => ({
    userId: item.userId,
    userNickname: item.userNickname,
    userPhone: item.userPhone,
    couponName: item.couponName,
    couponType: item.couponType,
    faceValue: formatFaceValue(item),
    validPeriod: item.validPeriod,
    statusText: item.statusText,
    couponCode: item.couponCode,
    orderNo: item.orderNo,
  }))
  exportCsv(`user-coupons-${Date.now()}.csv`, rows, [
    { key: "userId", label: "用户ID" },
    { key: "userNickname", label: "用户昵称" },
    { key: "userPhone", label: "手机号" },
    { key: "couponName", label: "优惠券名称" },
    { key: "couponType", label: "优惠券类型" },
    { key: "faceValue", label: "面额" },
    { key: "validPeriod", label: "有效期" },
    { key: "statusText", label: "使用状态" },
    { key: "couponCode", label: "券码" },
    { key: "orderNo", label: "关联订单" },
  ])
  ElMessage.success("用户优惠券导出成功")
}

async function loadLotteryActivities() {
  lotteryLoading.value = true
  try {
    const response = await getLotteryActivities({
      keyword: lotteryQuery.keyword || undefined,
      status: lotteryQuery.status,
    })
    lotteryActivities.value = response.data || []
  } finally {
    lotteryLoading.value = false
  }
}

async function loadLotterySelectOptions() {
  const [schoolRes, campusRes, couponRes] = await Promise.all([
    getSchools().catch(() => ({ data: [] })),
    getCampuses().catch(() => ({ data: [] })),
    getCouponTemplates({ pageNum: 1, pageSize: 1000 }).catch(() => ({ data: { records: [] } })),
  ])

  schoolOptions.value = (schoolRes.data || []).map((item) => ({
    label: item.schoolName,
    value: item.id,
  }))
  campusOptions.value = (campusRes.data || []).map((item) => ({
    label: `${item.campusName}${item.schoolName ? `（${item.schoolName}）` : ""}`,
    value: item.id,
    schoolId: item.schoolId,
  }))
  const couponRecords = getPageData(couponRes).records || []
  couponTemplateOptions.value = couponRecords.map((item) => ({
    label: `${item.couponName}（ID:${item.id}）`,
    value: item.id,
  }))
}

function handleLotterySchoolChange() {
  if (!lotteryEditForm.campusId) return
  const exists = filteredCampusOptions.value.some((item) => Number(item.value) === Number(lotteryEditForm.campusId))
  if (!exists) {
    lotteryEditForm.campusId = undefined
  }
}

function handleLotterySearch() {
  loadLotteryActivities()
}

function handleLotteryReset() {
  Object.assign(lotteryQuery, { keyword: "", status: undefined })
  loadLotteryActivities()
}

function openLotteryEdit(row) {
  Object.assign(lotteryEditForm, createDefaultLotteryEditForm())
  if (row) {
    Object.assign(lotteryEditForm, cloneData(row))
  } else {
    const now = new Date()
    const later = new Date(now.getTime() + 30 * 24 * 3600 * 1000)
    lotteryEditForm.startTime = now.toISOString().slice(0, 19)
    lotteryEditForm.endTime = later.toISOString().slice(0, 19)
    if (schoolOptions.value.length) {
      lotteryEditForm.schoolId = schoolOptions.value[0].value
    }
  }
  lotteryEditVisible.value = true
}

async function submitLotteryEdit() {
  const payload = {
    activityCode: lotteryEditForm.activityCode || undefined,
    activityName: lotteryEditForm.activityName,
    schoolId: lotteryEditForm.schoolId || undefined,
    campusId: lotteryEditForm.campusId || undefined,
    costPoints: Number(lotteryEditForm.costPoints || 0),
    dailyLimitPerUser: Number(lotteryEditForm.dailyLimitPerUser || 0),
    totalLimitPerUser: Number(lotteryEditForm.totalLimitPerUser || 0),
    status: lotteryEditForm.status,
    startTime: lotteryEditForm.startTime,
    endTime: lotteryEditForm.endTime,
    ruleJson: lotteryEditForm.ruleJson || undefined,
  }
  if (!payload.activityName) {
    ElMessage.warning("请输入活动名称")
    return
  }
  if (!payload.schoolId) {
    ElMessage.warning("请选择学校")
    return
  }
  if (!payload.startTime || !payload.endTime) {
    ElMessage.warning("请选择活动时间")
    return
  }
  if (lotteryEditForm.id) {
    await updateLotteryActivity(lotteryEditForm.id, payload)
    ElMessage.success("活动已更新")
  } else {
    await createLotteryActivity(payload)
    ElMessage.success("活动已创建")
  }
  lotteryEditVisible.value = false
  await loadLotteryActivities()
}

async function handleDeleteLottery(row) {
  await ElMessageBox.confirm(`确认删除活动【${row.activityName}】吗？`, "提示", { type: "warning" })
  await deleteLotteryActivity(row.id)
  ElMessage.success("活动已删除")
  await loadLotteryActivities()
}

async function openPrizeDialog(activity) {
  currentLotteryActivity.value = activity
  prizeDialogVisible.value = true
  await loadLotteryPrizes()
}

async function loadLotteryPrizes() {
  if (!currentLotteryActivity.value?.id) return
  prizeLoading.value = true
  try {
    const response = await getLotteryPrizes({ activityId: currentLotteryActivity.value.id })
    lotteryPrizes.value = response.data || []
  } finally {
    prizeLoading.value = false
  }
}

function openPrizeEdit(row) {
  Object.assign(prizeEditForm, createDefaultPrizeEditForm())
  prizeEditForm.activityId = currentLotteryActivity.value?.id
  if (row) {
    Object.assign(prizeEditForm, cloneData(row))
  }
  prizeEditVisible.value = true
}

async function submitPrizeEdit() {
  if (!prizeEditForm.activityId) {
    ElMessage.warning("请先选择活动")
    return
  }
  if (!prizeEditForm.prizeName) {
    ElMessage.warning("请输入奖品名称")
    return
  }
  const payload = {
    activityId: prizeEditForm.activityId,
    prizeName: prizeEditForm.prizeName,
    prizeType: prizeEditForm.prizeType,
    prizeValue: Number(prizeEditForm.prizeValue || 0),
    couponTemplateId: prizeEditForm.couponTemplateId || undefined,
    weight: Number(prizeEditForm.weight || 1),
    totalStock: Number(prizeEditForm.totalStock || 0),
    remainStock: Number(prizeEditForm.remainStock || 0),
    status: prizeEditForm.status,
    sortNo: Number(prizeEditForm.sortNo || 0),
  }
  if (prizeEditForm.id) {
    await updateLotteryPrize(prizeEditForm.id, payload)
    ElMessage.success("奖品已更新")
  } else {
    await createLotteryPrize(payload)
    ElMessage.success("奖品已新增")
  }
  prizeEditVisible.value = false
  await loadLotteryPrizes()
  await loadLotteryActivities()
}

async function handleDeletePrize(row) {
  await ElMessageBox.confirm(`确认删除奖品【${row.prizeName}】吗？`, "提示", { type: "warning" })
  await deleteLotteryPrize(row.id)
  ElMessage.success("奖品已删除")
  await loadLotteryPrizes()
  await loadLotteryActivities()
}

async function loadDrawRecords() {
  drawLoading.value = true
  try {
    const response = await getLotteryDrawRecords({
      activityId: drawQuery.activityId || undefined,
      userId: drawQuery.userId || undefined,
    })
    drawRecords.value = response.data || []
  } finally {
    drawLoading.value = false
  }
}

async function loadPointLedgers() {
  pointLoading.value = true
  try {
    const response = await getPointLedgerPage({
      userId: drawQuery.userId || undefined,
    })
    pointLedgers.value = response.data || []
  } finally {
    pointLoading.value = false
  }
}

async function loadPointRules() {
  const response = await getPointRules()
  const data = response.data || {}
  Object.assign(pointRuleForm, {
    orderFinishPoints: Number(data.orderFinishPoints || 0),
    orderPayPoints: Number(data.orderPayPoints || 0),
    dailySignPoints: Number(data.dailySignPoints ?? data.dailyLoginPoints ?? 0),
  })
}

async function handleSavePointRules() {
  await updatePointRules({
    orderFinishPoints: Number(pointRuleForm.orderFinishPoints || 0),
    orderPayPoints: Number(pointRuleForm.orderPayPoints || 0),
    dailySignPoints: Number(pointRuleForm.dailySignPoints || 0),
  })
  ElMessage.success("积分规则已保存")
  await loadPointRules()
}

async function loadUserSelectData() {
  userSelectLoading.value = true
  try {
    const response = await getUserPage({
      keyword: userSelectQuery.keyword || undefined,
      status: userSelectQuery.status,
      pageNum: userSelectQuery.pageNum,
      pageSize: userSelectQuery.pageSize,
    })
    const page = getPageData(response)
    userSelectTableData.value = page.records || []
    userSelectTotal.value = page.total || 0
  } finally {
    userSelectLoading.value = false
  }
}

function openUserSelect() {
  userSelectVisible.value = true
  if (!userSelectTableData.value.length) {
    loadUserSelectData()
  }
}

function handleUserSelectSearch() {
  userSelectQuery.pageNum = 1
  loadUserSelectData()
}

function handleUserSelectReset() {
  Object.assign(userSelectQuery, {
    keyword: "",
    status: undefined,
    pageNum: 1,
    pageSize: 10,
  })
  loadUserSelectData()
}

function chooseAdjustUser(row) {
  if (!row) return
  const nickname = row.nickname || row.userNo || `用户${row.id}`
  const phone = row.phone || "-"
  manualPointForm.userId = Number(row.id)
  manualPointForm.userLabel = `${nickname}（ID: ${row.id}，手机号: ${phone}）`
  userSelectVisible.value = false
}

async function handleManualAdjust() {
  const userId = Number(manualPointForm.userId)
  const pointsDelta = Number(manualPointForm.pointsDelta || 0)
  if (!userId) {
    ElMessage.warning("请选择用户")
    return
  }
  if (!pointsDelta) {
    ElMessage.warning("积分调整值不能为0")
    return
  }
  await manualAdjustPoints({
    userId,
    pointsDelta,
    remark: manualPointForm.remark,
  })
  ElMessage.success("调分成功")
  manualPointForm.pointsDelta = 0
  manualPointForm.remark = ""
  await loadPointLedgers()
}

function handleSearch() {
  query.pageNum = 1
  loadData()
}

function handleReset() {
  Object.assign(query, {
    keyword: "",
    couponType: "",
    status: "",
    validRange: [],
    sortProp: "createdTime",
    sortOrder: "descending",
    pageNum: 1,
    pageSize: 10,
  })
  loadData()
}

function handleSelectionChange(rows) {
  selectedRows.value = rows || []
}

function handleSortChange({ prop, order }) {
  query.sortProp = prop || "createdTime"
  query.sortOrder = order || "descending"
  loadData()
}

async function showDetail(id) {
  const response = await getCouponTemplateDetail(id)
  detail.value = response.data
  drawerVisible.value = true
}

function openEdit(row) {
  Object.assign(editForm, createDefaultEditForm())
  editStep.value = 0
  if (row) {
    Object.assign(editForm, {
      ...cloneData(row),
      serviceScopes: normalizeToArray(row.serviceScopes || row.serviceScopeJson),
      applicableRanges: normalizeToArray(row.applicableRanges || row.applicableRangeJson),
      validRange:
        row.validType === "固定时间"
          ? [row.validStartTime || "", row.validEndTime || ""]
          : [],
    })
  }
  editVisible.value = true
}

async function handleNameBlur() {
  if (!editForm.couponName) return
  const response = await checkCouponTemplateName({ couponName: editForm.couponName, excludeId: editForm.id })
  if (response.data?.duplicate) {
    ElMessage.warning("优惠券名称已存在，请重新输入")
  }
}

function validateEditStep(step) {
  if (step === 0) {
    if (!editForm.couponName) return "请输入优惠券名称"
    if (!editForm.couponType) return "请选择优惠券类型"
    if (Number(editForm.thresholdAmount) < 0) return "使用门槛不能小于 0"
    if (editForm.couponType === "折扣") {
      if (!editForm.discountRate || editForm.discountRate <= 0 || editForm.discountRate > 10) return "折扣值需在 0~10 之间"
    } else if (!editForm.discountAmount || Number(editForm.discountAmount) <= 0) {
      return "请输入有效的优惠面额"
    }
  }
  if (step === 1) {
    if (!editForm.totalCount || Number(editForm.totalCount) <= 0) return "发放总量必须大于 0"
    if (!editForm.perUserLimit || Number(editForm.perUserLimit) <= 0) return "每人限领必须大于 0"
    if (editForm.validType === "固定时间") {
      if (!editForm.validRange?.length) return "请选择固定有效期"
    } else if (!editForm.validDays || Number(editForm.validDays) <= 0) {
      return "请输入领券后有效天数"
    }
  }
  return ""
}

function handleEditNext() {
  const message = validateEditStep(editStep.value)
  if (message) {
    ElMessage.warning(message)
    return
  }
  editStep.value += 1
}

function buildEditPayload() {
  return {
    couponName: editForm.couponName,
    couponType: editForm.couponType,
    couponDesc: editForm.couponDesc,
    thresholdAmount: Number(editForm.thresholdAmount || 0),
    discountAmount: editForm.couponType === "折扣" ? 0 : Number(editForm.discountAmount || 0),
    discountRate: editForm.couponType === "折扣" ? Number(editForm.discountRate || 0) : undefined,
    maxDiscountAmount: editForm.couponType === "折扣" ? Number(editForm.maxDiscountAmount || 0) || undefined : undefined,
    totalCount: Number(editForm.totalCount || 0),
    perUserLimit: Number(editForm.perUserLimit || 1),
    validType: editForm.validType,
    validStartTime: editForm.validType === "固定时间" ? editForm.validRange?.[0] : undefined,
    validEndTime: editForm.validType === "固定时间" ? editForm.validRange?.[1] : undefined,
    validDays: editForm.validType === "领券后天数" ? Number(editForm.validDays || 0) : undefined,
    serviceScopeJson: editForm.serviceScopes,
    applicableRangeType: editForm.applicableRangeType,
    applicableRangeJson: editForm.applicableRanges,
    status: editForm.status,
  }
}

async function submitEdit() {
  const message = validateEditStep(editStep.value)
  if (message) {
    ElMessage.warning(message)
    return
  }
  const payload = buildEditPayload()
  await handleNameBlur()
  if (editForm.id) {
    await updateCouponTemplate(editForm.id, payload)
    ElMessage.success("优惠券已更新")
  } else {
    await createCouponTemplate(payload)
    ElMessage.success("优惠券已创建")
  }
  editVisible.value = false
  await loadData()
}
async function handleDelete(row, mode) {
  const modeText = mode === "physical" ? "物理删除" : "逻辑删除"
  await ElMessageBox.confirm(`确认要${modeText}优惠券【${row.couponName}】吗？`, "提示", { type: "warning" })
  await deleteCouponTemplate(row.id, { mode })
  ElMessage.success(`${modeText}成功`)
  await loadData()
}

async function handleBatchDelete(mode) {
  const modeText = mode === "physical" ? "物理删除" : "逻辑删除"
  await ElMessageBox.confirm(`确认要${modeText}已选中的 ${selectedRows.value.length} 张优惠券吗？`, "二次确认", { type: "warning" })
  const response = await batchDeleteCouponTemplates({ ids: selectedRows.value.map((item) => item.id), mode })
  const data = response.data || {}
  if (data.failCount) {
    ElMessage.warning(`已完成，成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
  } else {
    ElMessage.success(`批量${modeText}成功`)
  }
  await loadData()
}

function openIssue(row) {
  Object.assign(issueForm, createDefaultIssueForm())
  Object.keys(issuePreview).forEach((key) => delete issuePreview[key])
  issueUserOptions.value = []
  latestIssueLog.value = null
  currentTemplate.value = row
  issueVisible.value = true
  startIssuePolling(row.id)
}

function handleIssueModeChange() {
  issueForm.memberLevels = []
  issueForm.registerRange = []
  issueForm.minOrderCount = 0
  issueForm.maxOrderCount = undefined
  issueForm.keyword = ""
  issueForm.identifierText = ""
  issueForm.userIds = []
  issueUserOptions.value = []
}

async function searchUsers() {
  const response = await searchCouponUsers({ keyword: issueForm.keyword, limit: 30 })
  issueUserOptions.value = response.data || []
}

function handleIssueUserSelection(rows) {
  issueForm.userIds = (rows || []).map((item) => item.id)
}

function handleImportFileChange(file) {
  const rawFile = file?.raw
  if (!rawFile) return
  const reader = new FileReader()
  reader.onload = () => {
    issueForm.identifierText = String(reader.result || "")
    ElMessage.success("导入内容已写入指定用户输入框")
  }
  reader.readAsText(rawFile, "utf-8")
}

function buildIssuePayload() {
  return {
    issueMode: issueForm.issueMode,
    memberLevels: issueForm.memberLevels,
    registerStart: issueForm.registerRange?.[0],
    registerEnd: issueForm.registerRange?.[1],
    minOrderCount: issueForm.minOrderCount,
    maxOrderCount: issueForm.maxOrderCount,
    userIds: issueForm.userIds,
    identifiers: normalizeToArray(issueForm.identifierText),
    notifyChannels: issueForm.notifyChannels,
  }
}

async function handlePreviewIssue() {
  if (!currentTemplate.value?.id) return
  const response = await previewCouponIssue(currentTemplate.value.id, buildIssuePayload())
  Object.assign(issuePreview, response.data || {})
}

async function submitIssue() {
  if (!currentTemplate.value?.id) return
  await handlePreviewIssue()
  await ElMessageBox.confirm("确认按当前筛选条件创建发放任务吗？", "提示", { type: "warning" })
  const response = await issueCouponTemplate(currentTemplate.value.id, buildIssuePayload())
  ElMessage.success(response.message || "发放任务已创建")
  await fetchLatestIssueLog(currentTemplate.value.id)
  await loadData()
}


async function handleRetryIssue() {
  if (!latestIssueLog.value?.id) return
  await retryCouponIssue(latestIssueLog.value.id)
  ElMessage.success("已发起失败重试")
  await fetchLatestIssueLog(currentTemplate.value.id)
}
async function fetchLatestIssueLog(templateId) {
  const response = await getCouponIssueLogs({ templateId, pageNum: 1, pageSize: 1 })
  latestIssueLog.value = response.data?.records?.[0] || null
}

function startIssuePolling(templateId) {
  stopIssuePolling()
  fetchLatestIssueLog(templateId)
  issuePollingTimer.value = window.setInterval(async () => {
    await fetchLatestIssueLog(templateId)
    if (!["PENDING", "PROCESSING"].includes(latestIssueLog.value?.taskStatus)) {
      stopIssuePolling()
    }
  }, 3000)
}

function stopIssuePolling() {
  if (issuePollingTimer.value) {
    window.clearInterval(issuePollingTimer.value)
    issuePollingTimer.value = null
  }
}

async function handleExport() {
  const response = await exportCouponTemplates(getQueryParams())
  const rows = (response.data || []).map((item) => ({
    id: item.id,
    couponName: item.couponName,
    couponType: item.couponType,
    thresholdAmount: formatCurrency(item.thresholdAmount),
    faceValue: formatFaceValue(item),
    totalCount: item.totalCount,
    stockCount: item.stockCount,
    receivedCount: item.receivedCount,
    usedCount: item.usedCount,
    statusText: item.statusText,
    validity: formatValidity(item),
    perUserLimit: item.perUserLimit,
  }))
  exportCsv(`coupon-templates-${Date.now()}.csv`, rows, [
    { key: "id", label: "ID" },
    { key: "couponName", label: "优惠券名称" },
    { key: "couponType", label: "类型" },
    { key: "thresholdAmount", label: "使用门槛" },
    { key: "faceValue", label: "面额/规则" },
    { key: "totalCount", label: "总量" },
    { key: "stockCount", label: "实时库存" },
    { key: "receivedCount", label: "已发放" },
    { key: "usedCount", label: "已使用" },
    { key: "statusText", label: "状态" },
    { key: "validity", label: "有效期" },
    { key: "perUserLimit", label: "每人限领" },
  ])
  ElMessage.success("导出成功")
}

function formatCurrency(value) {
  return `¥${Number(value || 0).toFixed(2)}`
}

function formatFaceValue(row) {
  if (row.couponType === "折扣") {
    const maxText = row.maxDiscountAmount ? `，最高减免 ${formatCurrency(row.maxDiscountAmount)}` : ""
    return `${Number(row.discountRate || 0).toFixed(1)} 折${maxText}`
  }
  return formatCurrency(row.discountAmount)
}

function formatValidity(row) {
  if (row.validType === "领券后天数") return `领券后 ${row.validDays || 0} 天有效`
  return `${row.validStartTime || "-"} ~ ${row.validEndTime || "-"}`
}

function formatRange(row) {
  if (row.applicableRangeType === "ALL") return "全部业务"
  return (row.applicableRanges || []).join("、") || "-"
}

function userCouponStatusTagType(status) {
  return {
    0: "success",
    1: "info",
    2: "warning",
  }[status] || "info"
}

function statusTagType(statusCode) {
  return {
    ENABLED: "success",
    DISABLED: "info",
    EXPIRED: "warning",
    DELETED: "danger",
  }[statusCode] || "info"
}

function normalizeToArray(value) {
  if (Array.isArray(value)) return value.filter(Boolean)
  if (!value) return []
  if (typeof value === "string") {
    try {
      const parsed = JSON.parse(value)
      if (Array.isArray(parsed)) return parsed.filter(Boolean)
    } catch (error) {
      return value.split(/[\n,，\s]+/).filter(Boolean)
    }
  }
  return []
}

onMounted(() => {
  loadData()
  loadUserCouponData()
  loadLotteryActivities()
  loadLotterySelectOptions()
  loadDrawRecords()
  loadPointLedgers()
  loadPointRules()
})
onBeforeUnmount(stopIssuePolling)
</script>

<style lang="scss" scoped>
.coupon-page {
  .toolbar-row {
    display: flex;
    justify-content: space-between;
    gap: 16px;
    margin: 12px 0 16px;
    flex-wrap: wrap;
  }

  .toolbar-btn {
    min-width: 108px;
    height: 38px;
    font-weight: 600;
    border-radius: 12px;
  }

  .column-panel {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px 12px;
  }

  .pager {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
  }

  .stats-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
    margin-bottom: 16px;
  }

  .stat-card,
  .preview-card {
    background: #f7f9fc;
    border: 1px solid #eef2f8;
    border-radius: 16px;
    padding: 18px;
  }

  .stat-label,
  .preview-title {
    color: #7a869a;
    font-size: 13px;
    margin-bottom: 8px;
  }

  .stat-value {
    font-size: 28px;
    font-weight: 700;
    color: #1f2937;
  }

  .drawer-block {
    margin-top: 16px;
  }

  .steps-bar {
    margin-bottom: 20px;
  }

  .edit-form {
    min-height: 320px;
  }

  .issue-layout {
    display: grid;
    grid-template-columns: 1.5fr 1fr;
    gap: 16px;
  }

  .issue-preview {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .preview-row {
    display: flex;
    justify-content: space-between;
    padding: 8px 0;
    color: #4b5563;
  }

  .preview-warn {
    margin-top: 8px;
    padding: 10px 12px;
    background: #fff7ed;
    border-radius: 12px;
    color: #c2410c;
    line-height: 1.7;
  }

  .preview-empty {
    color: #94a3b8;
    padding-top: 12px;
  }
}

.filter-form {
  margin-bottom: 8px;
}

@media (max-width: 1200px) {
  .coupon-page .stats-grid,
  .coupon-page .issue-layout {
    grid-template-columns: 1fr;
  }
}
</style>
