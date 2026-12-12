<template>
  <div class="page">
    <div class="head">
      <div>
        <h2 class="title">数据看板</h2>
        <p class="text-muted">仅平台管理人员可见；统计口径为「已发布」活动</p>
      </div>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <div v-loading="loading">
      <div class="stat-grid">
        <div class="stat-card">
          <div class="stat-value">{{ stats.activityCount }}</div>
          <div class="stat-label">已发布活动</div>
        </div>
        <div class="stat-card accent">
          <div class="stat-value">{{ stats.openActivityCount }}</div>
          <div class="stat-label">可报名活动</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ stats.registrationCount }}</div>
          <div class="stat-label">累计报名人次</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ stats.userCount }}</div>
          <div class="stat-label">注册用户</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ stats.pendingApprovalCount }}</div>
          <div class="stat-label">待审批活动</div>
        </div>
        <div class="stat-card">
          <div class="stat-value">{{ stats.openTeamCount }}</div>
          <div class="stat-label">招募中队伍</div>
        </div>
      </div>

      <p class="text-muted avg">平均每场活动报名 {{ stats.averageRegistrations }} 人</p>

      <div class="chart-grid">
        <el-card shadow="never" class="block">
          <h3 class="block-title">活动分类占比</h3>
          <div ref="pieRef" class="chart"></div>
        </el-card>
        <el-card shadow="never" class="block">
          <h3 class="block-title">热门活动报名</h3>
          <div ref="barRef" class="chart"></div>
        </el-card>
      </div>

      <el-card shadow="never" class="block">
        <h3 class="block-title">最近报名</h3>
        <el-table :data="stats.recentRegistrations" border stripe style="width: 100%">
          <el-table-column prop="activityTitle" label="活动" min-width="220" />
          <el-table-column prop="username" label="报名人" width="120" />
          <el-table-column prop="remark" label="备注" min-width="180">
            <template #default="{ row }">{{ row.remark || '-' }}</template>
          </el-table-column>
          <el-table-column prop="createdAtText" label="报名时间" width="160" />
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { fetchStatsOverview } from '../api/stats'

const loading = ref(false)
const stats = ref({
  activityCount: 0,
  openActivityCount: 0,
  registrationCount: 0,
  userCount: 0,
  pendingApprovalCount: 0,
  openTeamCount: 0,
  averageRegistrations: 0,
  categoryStats: [],
  topActivities: [],
  recentRegistrations: []
})

const pieRef = ref()
const barRef = ref()
let pieChart = null
let barChart = null

async function load() {
  loading.value = true
  try {
    const res = await fetchStatsOverview()
    stats.value = res.data
    await nextTick()
    renderCharts()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  if (pieRef.value) {
    if (!pieChart) pieChart = echarts.init(pieRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c} 场（{d}%）' },
      legend: { bottom: 0, type: 'scroll' },
      series: [{
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['50%', '44%'],
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{d}%' },
        data: stats.value.categoryStats.map((item) => ({ name: item.label, value: item.count }))
      }]
    }, true)
  }

  if (barRef.value) {
    if (!barChart) barChart = echarts.init(barRef.value)
    const items = stats.value.topActivities
    barChart.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 16, right: 24, top: 24, bottom: 48, containLabel: true },
      xAxis: {
        type: 'category',
        data: items.map((item) => item.title.length > 8 ? item.title.slice(0, 8) + '…' : item.title),
        axisLabel: { interval: 0, rotate: 24, fontSize: 11 }
      },
      yAxis: { type: 'value', name: '报名人数', minInterval: 1 },
      series: [{
        type: 'bar',
        barMaxWidth: 48,
        itemStyle: {
          borderRadius: [6, 6, 0, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#c63d22' },
            { offset: 1, color: '#e29a86' }
          ])
        },
        label: { show: true, position: 'top', fontSize: 11 },
        data: items.map((item) => item.registrations)
      }]
    }, true)
  }
}

function handleResize() {
  pieChart?.resize()
  barChart?.resize()
}

onMounted(async () => {
  await load()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  pieChart?.dispose()
  barChart?.dispose()
  pieChart = null
  barChart = null
})
</script>

<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}

.title {
  margin: 0 0 4px;
  color: #10243a;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

.stat-card {
  background: #fff;
  border: 1px solid #dce3ec;
  border-radius: 12px;
  padding: 16px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #123a5e;
  line-height: 1.2;
}

.stat-card.accent .stat-value {
  color: #c63d22;
}

.stat-label {
  margin-top: 4px;
  font-size: 12.5px;
  color: #55677c;
}

.avg {
  margin: 12px 0 0;
  font-size: 13px;
}

.chart-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.2fr);
  gap: 16px;
  margin: 16px 0;
}

@media (max-width: 900px) {
  .chart-grid {
    grid-template-columns: 1fr;
  }
}

.block {
  border-radius: 12px;
}

.block-title {
  margin: 0 0 8px;
  font-size: 16px;
  color: #10243a;
}

.chart {
  width: 100%;
  height: 320px;
}
</style>
