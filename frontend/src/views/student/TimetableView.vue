<template>
  <div class="page">
    <el-card>
      <div class="toolbar">
        <span>我的课表</span>
        <el-button @click="loadSchedule">刷新</el-button>
      </div>

      <div v-loading="loading">
        <div class="grid-header">
          <div class="cell-header">节次</div>
          <div v-for="d in 7" :key="d" class="cell-header">{{ weekdayName(d) }}</div>
        </div>
        <div v-for="p in 14" :key="p" class="grid-row">
          <div class="cell-period">第 {{ p }} 节</div>
          <div v-for="d in 7" :key="d" class="cell">
            <el-tag
              v-for="item in cellItems(d, p)"
              :key="item.classId + '-' + item.timeText"
              size="small"
              class="course-tag"
            >
              {{ item.courseName }}<br />{{ item.location }}
            </el-tag>
          </div>
        </div>

        <div v-if="noTimeItems.length" class="no-time">
          <h4>时间待定</h4>
          <el-tag v-for="item in noTimeItems" :key="item.classId" class="course-tag">
            {{ item.courseName }}（{{ item.jxbmc }}）
          </el-tag>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getSchedule, type ScheduleItem } from '@/api/student'

const schedule = ref<ScheduleItem[]>([])
const loading = ref(false)

const flatMeetings = computed(() => {
  const list: Array<{
    classId: number
    courseName: string
    location: string
    weekday: number
    timeText: string
    periodStart: number
    periodEnd: number
  }> = []
  for (const item of schedule.value) {
    for (const m of item.meetings || []) {
      const nums = (m.periodText || '').match(/\d+/g)?.map(Number) || []
      const start = nums[0] ?? 1
      const end = nums[1] ?? start
      list.push({
        classId: item.classId,
        courseName: item.courseName,
        location: m.location || '',
        weekday: m.weekday,
        timeText: m.timeText,
        periodStart: start,
        periodEnd: end,
      })
    }
  }
  return list
})

function cellItems(day: number, period: number) {
  return flatMeetings.value.filter(
    (m) => m.weekday === day && period >= m.periodStart && period <= m.periodEnd
  )
}

const noTimeItems = computed(() =>
  schedule.value.filter((item) => !item.meetings || item.meetings.length === 0 || item.meetings.every((m) => m.weekday === 0))
)

function weekdayName(d: number) {
  return ['周一', '周二', '周三', '周四', '周五', '周六', '周日'][d - 1]
}

async function loadSchedule() {
  loading.value = true
  try {
    schedule.value = await getSchedule()
  } catch (e: any) {
    ElMessage.error(e?.message || '加载课表失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadSchedule)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
}
.grid-header,
.grid-row {
  display: grid;
  grid-template-columns: 80px repeat(7, 1fr);
}
.cell-header,
.cell-period,
.cell {
  border: 1px solid #ebeef5;
  min-height: 48px;
  padding: 4px;
  font-size: 12px;
}
.cell-header,
.cell-period {
  text-align: center;
  background: #fafafa;
  display: flex;
  align-items: center;
  justify-content: center;
}
.course-tag {
  margin: 2px 0;
  white-space: normal;
  height: auto;
  line-height: 1.4;
}
.no-time {
  margin-top: 16px;
}
</style>