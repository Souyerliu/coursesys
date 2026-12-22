<template>
  <div class="page" v-loading="loading">
    <el-row :gutter="12">
      <el-col :span="6">
        <el-card>
          <div class="stat-label">容量使用率</div>
          <div class="stat-value">{{ fillRatePercent }}%</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-label">已确认人数</div>
          <div class="stat-value">{{ overview?.enrolledCount ?? '-' }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-label">待释放名额</div>
          <div class="stat-value">{{ overview?.pendingReleaseCount ?? '-' }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="stat-label">满员教学班数</div>
          <div class="stat-value">{{ fullClassCount ?? '-' }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header>各轮志愿与中签统计</template>
      <div ref="roundChartRef" class="chart"></div>
    </el-card>

    <el-card>
      <template #header>热门教学班（按使用率）</template>
      <div ref="classChartRef" class="chart"></div>
      <el-table :data="classStats" size="small" style="margin-top: 12px">
        <el-table-column prop="jxbmc" label="教学班" min-width="200" />
        <el-table-column prop="courseName" label="课程名" min-width="150" />
        <el-table-column prop="capacity" label="容量" width="80" />
        <el-table-column prop="enrolledCount" label="已选" width="80" />
        <el-table-column prop="availableCount" label="余量" width="80" />
        <el-table-column label="使用率" width="100">
          <template #default="{ row }">{{ Math.round((row.fillRate ?? 0) * 100) }}%</template>
        </el-table-column>
        <el-table-column prop="bidCount" label="报名志愿数" width="110" />
        <el-table-column prop="winnerCount" label="中签数" width="100">
          <template #default="{ row }">{{ row.winnerCount ?? '-' }}</template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card>
      <template #header>第三轮放号统计</template>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="累计释放名额">
          {{ releaseStats?.totalReleased ?? '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="放号批次">
          {{ releaseStats?.batchCount ?? '-' }}
        </el-descriptions-item>
        <el-descriptions-item label="最近一次释放">
          {{ releaseStats?.lastReleasedAt ?? '-' }}
        </el-descriptions-item>
      </el-descriptions>
      <div class="hint">放号统计字段由后端放号接口提供，未接入时显示 -。</div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import {
  getStatsOverview,
  getRoundStats,
  getClassStats,
  type StatsOverview,
  type RoundStats,
  type ClassStats,
} from '@/api/admin'

const loading = ref(false)
const overview = ref<StatsOverview | null>(null)
const roundStats = ref<RoundStats[]>([])
const classStats = ref<ClassStats[]>([])

const releaseStats = ref<{
  totalReleased?: number
  batchCount?: number
  lastReleasedAt?: string
} | null>(null)

const roundChartRef = ref<HTMLDivElement | null>(null)
const classChartRef = ref<HTMLDivElement | null>(null)
let roundChart: echarts.ECharts | null = null
let classChart: echarts.ECharts | null = null

const fillRatePercent = computed(() => {
  const r = overview.value?.fillRate ?? 0
  return (r * 100).toFixed(1)
})

const fullClassCount = computed(() => {
  return classStats.value.filter((c) => c.capacity > 0 && c.availableCount === 0).length
})

function renderCharts() {
  if (roundChartRef.value) {
    roundChart ||= echarts.init(roundChartRef.value)
    const labels = roundStats.value.map((r) => `第${r.roundNo}轮`)
    roundChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['志愿数', '中签数', '落选数', '撤回数'] },
      xAxis: { type: 'category', data: labels },
      yAxis: { type: 'value' },
      series: [
        { name: '志愿数', type: 'bar', data: roundStats.value.map((r) => r.bidCount) },
        { name: '中签数', type: 'bar', data: roundStats.value.map((r) => r.winnerCount) },
        { name: '落选数', type: 'bar', data: roundStats.value.map((r) => r.loserCount) },
        { name: '撤回数', type: 'bar', data: roundStats.value.map((r) => r.withdrawnBidCount) },
      ],
    })
  }

  if (classChartRef.value) {
    classChart ||= echarts.init(classChartRef.value)
    const top = classStats.value.slice(0, 10)
    classChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        data: top.map((c) => c.courseName || c.jxbmc),
        axisLabel: { interval: 0, rotate: 30 },
      },
      yAxis: { type: 'value' },
      series: [
        {
          name: '使用率',
          type: 'bar',
          data: top.map((c) => Number(((c.fillRate ?? 0) * 100).toFixed(1))),
        },
      ],
    })
  }
}

async function load() {
  loading.value = true
  try {
    const [ov, rs, cs] = await Promise.all([
      getStatsOverview(),
      getRoundStats(),
      getClassStats({ sort: 'fillRate', limit: 20 }),
    ])
    overview.value = ov
    roundStats.value = rs
    classStats.value = cs
    await nextTick()
    renderCharts()
  } catch (e: any) {
    ElMessage.error(e?.message || '加载统计失败')
  } finally {
    loading.value = false
  }
}

function handleResize() {
  roundChart?.resize()
  classChart?.resize()
}

onMounted(() => {
  load()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  roundChart?.dispose()
  classChart?.dispose()
})
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.stat-label {
  color: #909399;
  font-size: 13px;
}
.stat-value {
  font-size: 22px;
  font-weight: 600;
  margin-top: 6px;
}
.chart {
  width: 100%;
  height: 320px;
}
.hint {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
}
</style>